package com.iqkv.foundation.billingservice.infrastructure.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Mirror of IAM's UserEvent consumed by the Billing service.
 * Only event types relevant to billing are handled; others are logged and discarded.
 */
public class UserEvent {

  public enum EventType {
    USER_CREATED,
    USER_UPDATED,
    USER_DELETED,
    USER_REMOVED   // membership removal from a specific tenant
  }

  private UUID userId;
  private String tenantId;
  private String email;
  private EventType eventType;
  private Instant occurredAt;

  public UserEvent() {
  }

  public UserEvent(final UUID userId, final String tenantId, final String email,
                   final EventType eventType, final Instant occurredAt) {
    this.userId = userId;
    this.tenantId = tenantId;
    this.email = email;
    this.eventType = eventType;
    this.occurredAt = occurredAt;
  }

  public UUID getUserId() {
    return userId;
  }

  public void setUserId(final UUID userId) {
    this.userId = userId;
  }

  public String getTenantId() {
    return tenantId;
  }

  public void setTenantId(final String tenantId) {
    this.tenantId = tenantId;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(final String email) {
    this.email = email;
  }

  public EventType getEventType() {
    return eventType;
  }

  public void setEventType(final EventType eventType) {
    this.eventType = eventType;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public void setOccurredAt(final Instant occurredAt) {
    this.occurredAt = occurredAt;
  }
}
