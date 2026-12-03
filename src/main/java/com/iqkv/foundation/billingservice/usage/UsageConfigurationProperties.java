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

import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.usage.spi.MetricUnit;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration for the usage-metering module, bound from {@code iqkv.usage}.
 *
 * <p>{@code metrics} declares the registered metric definitions; they are seeded into the
 * {@code usage_metric} catalog at startup (the same explicit, reviewable shape as the plan catalog).
 * {@code providers} maps a metric's {@code provider} name to the domain service that owns its source
 * of truth, used by the reconciliation job to pull authoritative gauge levels.
 *
 * @param metrics   metric definition per full {@code namespace.key} key
 * @param providers base endpoint of each provider, keyed by provider name
 */
@Validated
@ConfigurationProperties(prefix = "iqkv.usage")
public record UsageConfigurationProperties(
    Map<String, MetricSchema> metrics,
    Map<String, ProviderEndpoint> providers
) {

  public UsageConfigurationProperties {
    metrics = metrics == null ? Map.of() : Map.copyOf(metrics);
    providers = providers == null ? Map.of() : Map.copyOf(providers);
  }

  /**
   * A registered metric definition. The {@code namespace} and {@code metricKey} are derived from the
   * configuration key (split on the first dot).
   *
   * @param unit        unit values are expressed in
   * @param kind        capture semantics (counter or gauge)
   * @param aggregation how the value aggregates over a window
   * @param description human-readable description shown in reports
   * @param provider    name of the domain service that owns the source of truth
   * @param active      whether the metric is reconciled and served; defaults to true
   */
  public record MetricSchema(
      MetricUnit unit,
      MetricKind kind,
      PlanMeteringConfig.AggregationType aggregation,
      String description,
      String provider,
      Boolean active
  ) {
  }

  /**
   * A domain service that owns the source of truth for one or more metrics.
   *
   * @param baseUrl the service base URL (scheme, host and port)
   * @param prefix  the service's API prefix, for example {@code /api/v1/catalog}
   */
  public record ProviderEndpoint(String baseUrl, String prefix) {
  }
}
