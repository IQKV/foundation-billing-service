package com.iqkv.foundation.billingservice.usage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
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
        MetricUnit.BYTES, MetricKind.GAUGE, PlanMeteringConfig.AggregationType.LAST, "desc", "platform", true);
    final var endpoint = new UsageConfigurationProperties.ProviderEndpoint("http://platform", "/api/v1/platform");

    // Act
    final var properties = new UsageConfigurationProperties(
        Map.of(BillingMetricKeys.PLATFORM_STORAGE_BYTES, schema), Map.of("platform", endpoint));

    // Assert
    assertThat(properties.metrics()).containsEntry(BillingMetricKeys.PLATFORM_STORAGE_BYTES, schema);
    assertThat(properties.providers()).containsEntry("platform", endpoint);
  }
}
