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

import java.time.LocalDateTime;

import com.iqkv.foundation.billingservice.plan.PlanMeteringConfig;
import com.iqkv.foundation.usage.spi.MetricUnit;

/**
 * A registered metric definition in the metering catalog.
 *
 * <p>A metric is identified by its full key ({@code namespace.key}, for example
 * {@code catalog.storage.bytes}) and carries the metadata the neutral core needs: the unit values
 * are expressed in, whether it is a counter or a gauge, how it aggregates, and which domain service
 * owns the source of truth for reconciliation. It knows nothing domain-specific beyond the
 * {@code provider} name, keeping the store domain-agnostic.
 */
public class UsageMetric {

  private String metric;
  private String namespace;
  private String metricKey;
  private MetricUnit unit;
  private MetricKind kind;
  private PlanMeteringConfig.AggregationType aggregation;
  private String description;
  private String provider;
  private boolean active;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public String getMetric() {
    return metric;
  }

  public void setMetric(final String metric) {
    this.metric = metric;
  }

  public String getNamespace() {
    return namespace;
  }

  public void setNamespace(final String namespace) {
    this.namespace = namespace;
  }

  public String getMetricKey() {
    return metricKey;
  }

  public void setMetricKey(final String metricKey) {
    this.metricKey = metricKey;
  }

  public MetricUnit getUnit() {
    return unit;
  }

  public void setUnit(final MetricUnit unit) {
    this.unit = unit;
  }

  public MetricKind getKind() {
    return kind;
  }

  public void setKind(final MetricKind kind) {
    this.kind = kind;
  }

  public PlanMeteringConfig.AggregationType getAggregation() {
    return aggregation;
  }

  public void setAggregation(final PlanMeteringConfig.AggregationType aggregation) {
    this.aggregation = aggregation;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(final String description) {
    this.description = description;
  }

  public String getProvider() {
    return provider;
  }

  public void setProvider(final String provider) {
    this.provider = provider;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(final boolean active) {
    this.active = active;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(final LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(final LocalDateTime updatedAt) {
    this.updatedAt = updatedAt;
  }
}
