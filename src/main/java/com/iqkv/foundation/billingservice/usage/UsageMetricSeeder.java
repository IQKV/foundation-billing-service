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

package com.iqkv.foundation.billingservice.usage;

import java.util.Map;

import com.iqkv.foundation.billingservice.infrastructure.persistence.UsageMetricMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the {@code usage_metric} catalog from {@code iqkv.usage.metrics} at startup and refreshes the
 * in-memory {@link UsageMetricCatalog}.
 *
 * <p>Configuration is the source of truth: each declared metric is upserted so the catalog converges
 * to the declared set on every boot. Runs after Liquibase migrations and after the plan catalog seed.
 */
@Component
@Order(20) // Run after Liquibase migrations and the plan catalog seed
public class UsageMetricSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(UsageMetricSeeder.class);

  private final UsageConfigurationProperties usageProps;
  private final UsageMetricMapper usageMetricMapper;
  private final UsageMetricCatalog catalog;

  public UsageMetricSeeder(final UsageConfigurationProperties usageProps,
                           final UsageMetricMapper usageMetricMapper,
                           final UsageMetricCatalog catalog) {
    this.usageProps = usageProps;
    this.usageMetricMapper = usageMetricMapper;
    this.catalog = catalog;
  }

  @Override
  @Transactional
  public void run(final ApplicationArguments args) {
    final Map<String, UsageConfigurationProperties.MetricSchema> metrics = usageProps.metrics();
    if (metrics.isEmpty()) {
      log.debug("No usage metrics declared in configuration for seeding");
      return;
    }
    log.info("Seeding {} usage metric definitions from configuration", metrics.size());
    try {
      metrics.forEach(this::seedMetric);
      catalog.reload();
    } catch (final Exception e) {
      log.error("Failed to seed usage metric definitions: {}", e.getMessage(), e);
    }
  }

  private void seedMetric(final String key, final UsageConfigurationProperties.MetricSchema schema) {
    final int dot = key.indexOf('.');
    final UsageMetric metric = new UsageMetric();
    metric.setMetric(key);
    metric.setNamespace(dot > 0 ? key.substring(0, dot) : key);
    metric.setMetricKey(dot > 0 ? key.substring(dot + 1) : key);
    metric.setUnit(schema.unit());
    metric.setKind(schema.kind());
    metric.setAggregation(schema.aggregation());
    metric.setDescription(schema.description());
    metric.setProvider(schema.provider());
    metric.setActive(schema.active() == null || schema.active());
    usageMetricMapper.upsert(metric);
  }
}
