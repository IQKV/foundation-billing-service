package com.iqkv.foundation.billingservice.infrastructure.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

import com.iqkv.foundation.billingservice.plan.PlanEntitlement;
import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.billingservice.plan.PricingModel;

/**
 * Gateway-neutral configuration for a single product entry in the plan catalog.
 *
 * <p>Bound from {@code iqkv.billing.plan-catalog.products.<key>} in YAML.
 * {@code entitlement} is optional — {@link PlanEntitlement#NONE} is used when absent.
 * {@code pricingModel} is optional — defaults to {@link PricingModel#FLAT} when absent,
 * preserving backward compatibility for all existing plan definitions.
 *
 * <p>The {@code externalVariantId} component holds a Lemon Squeezy variant ID.
 * Operators must pre-create products/variants in the LS dashboard and set this value
 * before deployment. {@link BillingSeedRunner} writes it to
 * {@code plan_catalog.external_price_id} before calling
 * {@link com.iqkv.foundation.billingservice.gateway.port.PaymentGatewayPort#syncProduct}.
 * The Stripe adapter ignores this field entirely.
 */
public record ProductSchema(
    @NotBlank String planCode,
    @NotBlank String displayName,
    String description,
    @NotBlank String billingPeriod,
    @NotNull @Positive Integer priceMinor,
    @NotBlank String currency,
    PlanEntitlement entitlement,
    @NotBlank String scope,
    Boolean active,
    Integer trialPeriodDays,
    PricingModel pricingModel,
    // Lemon Squeezy variant ID (integer string). Ignored by the Stripe adapter.
    String externalVariantId,
    // Metering configuration (only for METERED pricing model)
    MeteringConfig metering
) {
  /**
   * Returns the effective pricing model, defaulting to {@link PricingModel#FLAT} when absent.
   */
  public PricingModel effectivePricingModel() {
    return pricingModel != null ? pricingModel : PricingModel.FLAT;
  }

  /**
   * Gateway-neutral configuration for metered billing.
   */
  public record MeteringConfig(
      @NotBlank String metricName,
      PlanMeteringConfig.AggregationType aggregationType,
      String externalMeterId,
      List<TierConfig> tiers
  ) {
  }

  /**
   * Configuration for a single tier in tiered metering.
   */
  public record TierConfig(
      Long upTo,
      @NotNull @Positive Integer unitPriceMinor
  ) {
  }
}
