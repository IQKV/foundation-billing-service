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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.usage.spi.MetricKeys;
import com.iqkv.foundation.usage.spi.MetricUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("UsageConfigurationProperties Unit Tests")
class UsageConfigurationPropertiesTest {

  @Test
  @DisplayName("Should default null maps to empty")
  void shouldDefaultNullMapsToEmpty() {
    // Act
    final var properties = new UsageConfigurationProperties(null, null);

    // Assert
    assertThat(properties.metrics()).isEmpty();
    assertThat(properties.providers()).isEmpty();
  }

  @Test
  @DisplayName("Should bind metric schemas and provider endpoints")
  void shouldBindMetricSchemasAndProviders() {
    // Arrange
    final var schema = new UsageConfigurationProperties.MetricSchema(
        MetricUnit.BYTES, MetricKind.GAUGE, PlanMeteringConfig.AggregationType.LAST, "desc", "catalog", true);
    final var endpoint = new UsageConfigurationProperties.ProviderEndpoint("http://catalog", "/api/v1/catalog");

    // Act
    final var properties = new UsageConfigurationProperties(
        Map.of(MetricKeys.CATALOG_STORAGE_BYTES, schema), Map.of("catalog", endpoint));

    // Assert
    assertThat(properties.metrics()).containsEntry(MetricKeys.CATALOG_STORAGE_BYTES, schema);
    assertThat(properties.providers()).containsEntry("catalog", endpoint);
  }
}
