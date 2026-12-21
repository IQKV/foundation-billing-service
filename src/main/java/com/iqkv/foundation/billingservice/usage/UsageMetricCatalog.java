package com.iqkv.foundation.billingservice.usage;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * In-memory view of the registered metric definitions, backed by the {@code usage_metric} catalog and
 * refreshed after seeding. Read-mostly: the definition set changes only when the catalog is re-seeded.
 */
@Component
public class UsageMetricCatalog {

  private final UsageMetricMapper usageMetricMapper;
  private volatile Map<String, UsageMetric> byMetric = Map.of();

  public UsageMetricCatalog(final UsageMetricMapper usageMetricMapper) {
    this.usageMetricMapper = usageMetricMapper;
  }

  /**
   * Reloads the catalog from the persisted metric definitions. Called after startup seeding.
   */
  public void reload() {
    byMetric = usageMetricMapper.findAllActive().stream()
        .collect(Collectors.toUnmodifiableMap(UsageMetric::getMetric, Function.identity()));
  }

  /**
   * Resolves a metric definition by its full {@code namespace.key}.
   *
   * @param metric the metric key
   * @return the definition, or empty when the metric is not registered or not active
   */
  public Optional<UsageMetric> resolve(final String metric) {
    return Optional.ofNullable(byMetric.get(metric));
  }

  /**
   * All active metric definitions.
   */
  public Collection<UsageMetric> all() {
    return byMetric.values();
  }

  /**
   * Active metric definitions owned by the given provider, for reconciliation.
   *
   * @param provider the provider name
   */
  public Collection<UsageMetric> byProvider(final String provider) {
    return byMetric.values().stream()
        .filter(m -> provider.equals(m.getProvider()))
        .toList();
  }
}
