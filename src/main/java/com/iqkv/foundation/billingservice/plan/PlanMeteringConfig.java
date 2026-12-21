package com.iqkv.foundation.billingservice.plan;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain entity for metering configuration attached to a plan.
 * Only applicable for plans with PricingModel.METERED.
 */
public class PlanMeteringConfig {
  private UUID id;
  private UUID planId;
  private String metricName;
  private AggregationType aggregationType;
  private String externalMeterId;
  private String tiersConfig;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public enum AggregationType {
    SUM,
    LAST,
    MAX,
    PER_SEAT
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getPlanId() {
    return planId;
  }

  public void setPlanId(UUID planId) {
    this.planId = planId;
  }

  public String getMetricName() {
    return metricName;
  }

  public void setMetricName(String metricName) {
    this.metricName = metricName;
  }

  public AggregationType getAggregationType() {
    return aggregationType;
  }

  public void setAggregationType(AggregationType aggregationType) {
    this.aggregationType = aggregationType;
  }

  public String getExternalMeterId() {
    return externalMeterId;
  }

  public void setExternalMeterId(String externalMeterId) {
    this.externalMeterId = externalMeterId;
  }

  public String getTiersConfig() {
    return tiersConfig;
  }

  public void setTiersConfig(String tiersConfig) {
    this.tiersConfig = tiersConfig;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(LocalDateTime updatedAt) {
    this.updatedAt = updatedAt;
  }
}
