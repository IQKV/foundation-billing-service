package com.iqkv.foundation.billingservice.usage;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Map;

import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.usage.spi.MetricUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsageMetricSeeder Unit Tests")
class UsageMetricSeederTest {

  @Mock
  private UsageMetricMapper usageMetricMapper;

  @Mock
  private UsageMetricCatalog catalog;

  @Mock
  private ApplicationArguments args;

  @Test
  @DisplayName("Should split the key and default an unspecified active flag to true")
  void shouldSeedMetricAndReloadCatalog() {
    // Arrange
    final var properties = properties(Map.of(
        BillingMetricKeys.PLATFORM_STORAGE_BYTES,
        schema(MetricUnit.BYTES, MetricKind.GAUGE, "platform", null)));
    final var seeder = new UsageMetricSeeder(properties, usageMetricMapper, catalog);

    // Act
    seeder.run(args);

    // Assert
    verify(usageMetricMapper).upsert(argThat(metric ->
        metric.getMetric().equals(BillingMetricKeys.PLATFORM_STORAGE_BYTES)
        && metric.getNamespace().equals("platform")
        && metric.getMetricKey().equals("storage.bytes")
        && metric.getProvider().equals("platform")
        && metric.isActive()));
    verify(catalog).reload();
  }

  @Test
  @DisplayName("Should honor an explicit inactive flag")
  void shouldHonorInactiveFlag() {
    // Arrange
    final var properties = properties(Map.of(
        BillingMetricKeys.PLATFORM_API_CALLS,
        schema(MetricUnit.COUNT, MetricKind.GAUGE, "platform", Boolean.FALSE)));
    final var seeder = new UsageMetricSeeder(properties, usageMetricMapper, catalog);

    // Act
    seeder.run(args);

    // Assert
    verify(usageMetricMapper).upsert(argThat(metric -> !metric.isActive()));
  }

  @Test
  @DisplayName("Should do nothing when no metrics are declared")
  void shouldDoNothingWhenNoMetricsDeclared() {
    // Arrange
    final var seeder = new UsageMetricSeeder(properties(Map.of()), usageMetricMapper, catalog);

    // Act
    seeder.run(args);

    // Assert
    verifyNoInteractions(usageMetricMapper, catalog);
  }

  private UsageConfigurationProperties properties(final Map<String, UsageConfigurationProperties.MetricSchema> metrics) {
    return new UsageConfigurationProperties(metrics, Map.of());
  }

  private UsageConfigurationProperties.MetricSchema schema(final MetricUnit unit, final MetricKind kind,
                                                           final String provider, final Boolean active) {
    return new UsageConfigurationProperties.MetricSchema(
        unit, kind, PlanMeteringConfig.AggregationType.LAST, "description", provider, active);
  }
}
