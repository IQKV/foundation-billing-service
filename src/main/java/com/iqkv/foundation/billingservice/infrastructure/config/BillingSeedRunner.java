/*
 * Copyright 2026 iQKV Foundation Team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.iqkv.foundation.billingservice.infrastructure.config;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.iqkv.foundation.billingservice.gateway.port.PaymentGatewayPort;
import com.iqkv.foundation.billingservice.infrastructure.persistence.PlanMapper;
import com.iqkv.foundation.billingservice.infrastructure.persistence.PlanMeteringConfigMapper;
import com.iqkv.foundation.billingservice.plan.Plan;
import com.iqkv.foundation.billingservice.plan.PlanEntitlement;
import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.billingservice.plan.PricingModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Seeds the plan catalog and synchronizes it with the active payment gateway on startup.
 *
 * <p>Iterates over products defined in {@code iqkv.billing.plan-catalog.products},
 * ensuring they exist in the local database (source of truth) and are synchronized
 * with the active payment gateway.
 *
 * <p>For Stripe: creates/updates products and prices programmatically via the Stripe SDK,
 * reconciling with an already-managed Stripe product by {@code plan_code} metadata so a lost
 * local external ID (e.g. after a rolled-back seeding transaction) does not create duplicates.
 * For Lemon Squeezy: performs a read-only variant verification; the {@code externalVariantId}
 * field from YAML is pre-populated into {@code plan.externalPriceId} before the call so
 * the LS adapter can look up the variant without creating anything.
 *
 * <p>The typed {@link PlanEntitlement} from each product schema is serialized to JSON
 * and stored in the {@code entitlement} column for observability. It is never read
 * back from the DB for access decisions — the in-memory {@code PlanFeatureRegistry}
 * is the authoritative source at runtime.
 */
@Component
@Order(10) // Run after Liquibase migrations
public class BillingSeedRunner implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(BillingSeedRunner.class);

  private final BillingConfigurationProperties billingProps;
  private final PaymentGatewayPort paymentGatewayPort;
  private final PlanMapper planMapper;
  private final PlanMeteringConfigMapper planMeteringConfigMapper;
  private final JsonMapper jsonMapper;
  private final TransactionTemplate transactionTemplate;

  public BillingSeedRunner(final BillingConfigurationProperties billingProps,
                           final PaymentGatewayPort paymentGatewayPort,
                           final PlanMapper planMapper,
                           final PlanMeteringConfigMapper planMeteringConfigMapper,
                           final JsonMapper jsonMapper,
                           final PlatformTransactionManager transactionManager) {
    this.billingProps = billingProps;
    this.paymentGatewayPort = paymentGatewayPort;
    this.planMapper = planMapper;
    this.planMeteringConfigMapper = planMeteringConfigMapper;
    this.jsonMapper = jsonMapper;
    this.transactionTemplate = new TransactionTemplate(transactionManager);
  }

  @Override
  public void run(final ApplicationArguments args) {
    final Collection<ProductSchema> products = billingProps.planCatalog().products().values();
    if (products.isEmpty()) {
      log.debug("No products found in configuration for seeding");
      return;
    }

    log.info("Seeding {} products from configuration to plan catalog", products.size());

    // Each product syncs in its own transaction so a failure (or an aborted DB statement) on one
    // product cannot roll back the persisted external IDs of the others.
    for (final ProductSchema schema : products) {
      try {
        transactionTemplate.executeWithoutResult(status -> syncProduct(schema));
      } catch (final Exception e) {
        log.error("Failed to seed/sync product {}: {}", schema.planCode(), e.getMessage(), e);
      }
    }
  }

  private void syncProduct(final ProductSchema schema) {
    final Plan plan = planMapper.findByPlanCode(schema.planCode())
        .orElseGet(() -> {
          final Plan newPlan = new Plan();
          newPlan.setPlanCode(schema.planCode());
          log.debug("Plan {} not found in local catalog, creating new entry", schema.planCode());
          return newPlan;
        });

    final PlanEntitlement planEntitlement = schema.entitlement() != null ? schema.entitlement() : PlanEntitlement.NONE;

    plan.setDisplayName(schema.displayName());
    plan.setDescription(schema.description());
    plan.setBillingPeriod(schema.billingPeriod());
    plan.setPriceMinor(schema.priceMinor());
    plan.setCurrency(schema.currency());
    plan.setEntitlement(serializeEntitlement(planEntitlement, schema.planCode()));
    plan.setScope(schema.scope());
    plan.setActive(schema.active() != null ? schema.active() : Boolean.TRUE);
    plan.setTrialPeriodDays(schema.trialPeriodDays() != null && schema.trialPeriodDays() > 0
        ? schema.trialPeriodDays() : null);
    plan.setPricingModel(schema.effectivePricingModel().name());
    plan.setGatewayType(paymentGatewayPort.getGatewayType().name());

    // For Lemon Squeezy: pre-populate externalPriceId from the YAML-configured variant ID
    // so the LS adapter can verify it without creating a new variant.
    // For Stripe: externalPriceId is managed by the adapter itself (set to null here if blank).
    if (schema.externalVariantId() != null && !schema.externalVariantId().isBlank()
        && (plan.getExternalPriceId() == null || plan.getExternalPriceId().isBlank())) {
      plan.setExternalPriceId(schema.externalVariantId());
      log.debug("Pre-populated externalPriceId from externalVariantId for plan {}", schema.planCode());
    }

    final boolean isNew = plan.getId() == null;
    if (isNew) {
      planMapper.insert(plan);
    } else {
      planMapper.update(plan);
    }

    // Capture state before sync to detect changes made by the gateway adapter
    final String priceIdBefore = plan.getExternalPriceId();
    final String productIdBefore = plan.getExternalProductId();

    log.debug("Synchronizing plan {} with payment gateway", plan.getPlanCode());
    paymentGatewayPort.syncProduct(plan);

    // Only persist if the adapter actually changed the external IDs (avoids spurious UPDATE).
    // For LS the read-only adapter returns the existing IDs unchanged — no UPDATE issued.
    final boolean externalIdsChanged =
        !java.util.Objects.equals(plan.getExternalPriceId(), priceIdBefore)
        || !java.util.Objects.equals(plan.getExternalProductId(), productIdBefore);

    if (externalIdsChanged) {
      planMapper.update(plan);
      log.debug("Persisted updated external IDs for plan {}", plan.getPlanCode());
    }

    // Warn when LS gateway is active and a plan still has no variant ID configured
    if (plan.getExternalPriceId() == null || plan.getExternalPriceId().isBlank()) {
      log.warn("Plan '{}' has no externalPriceId after gateway sync. "
               + "If using Lemon Squeezy, set 'externalVariantId' in "
               + "iqkv.billing.plan-catalog.products.{} before going live.",
          plan.getPlanCode(), schema.planCode());
    }

    // Sync metering config (if applicable)
    syncMeteringConfig(schema, plan);

    log.info("Successfully seeded and synchronized plan: {}", plan.getPlanCode());
  }

  private void syncMeteringConfig(final ProductSchema schema, final Plan plan) {
    final ProductSchema.MeteringConfig meteringSchema = schema.metering();
    final Optional<PlanMeteringConfig> existingConfig = planMeteringConfigMapper.findByPlanId(plan.getId());

    if (schema.effectivePricingModel() != PricingModel.METERED) {
      // If not a metered plan, delete any existing config
      existingConfig.ifPresent(config -> planMeteringConfigMapper.deleteByPlanId(plan.getId()));
      return;
    }

    // If metered plan but no config provided: warn and skip
    if (meteringSchema == null) {
      log.warn("Plan '{}' uses METERED pricing model but has no metering configuration", schema.planCode());
      return;
    }

    // Prepare config to persist
    final PlanMeteringConfig config;
    if (existingConfig.isPresent()) {
      config = existingConfig.get();
    } else {
      config = new PlanMeteringConfig();
      config.setId(UUID.randomUUID());
      config.setPlanId(plan.getId());
      config.setCreatedAt(LocalDateTime.now());
    }

    config.setMetricName(meteringSchema.metricName());
    config.setAggregationType(meteringSchema.aggregationType());
    config.setExternalMeterId(meteringSchema.externalMeterId());
    config.setTiersConfig(serializeTiersConfig(meteringSchema.tiers(), schema.planCode()));
    config.setUpdatedAt(LocalDateTime.now());

    if (existingConfig.isPresent()) {
      planMeteringConfigMapper.update(config);
    } else {
      planMeteringConfigMapper.insert(config);
    }

    log.debug("Successfully synced metering config for plan '{}'", schema.planCode());
  }

  private String serializeTiersConfig(final java.util.List<ProductSchema.TierConfig> tiers, final String planCode) {
    if (tiers == null || tiers.isEmpty()) {
      return null;
    }
    try {
      return jsonMapper.writeValueAsString(tiers);
    } catch (final Exception e) {
      log.warn("Failed to serialize tiers config for plan '{}', storing null", planCode, e);
      return null;
    }
  }

  private String serializeEntitlement(final PlanEntitlement planEntitlement, final String planCode) {
    try {
      return jsonMapper.writeValueAsString(planEntitlement);
    } catch (final Exception e) {
      log.warn("Failed to serialize PlanEntitlement for plan {}, storing null: {}", planCode, e.getMessage());
      return null;
    }
  }
}
