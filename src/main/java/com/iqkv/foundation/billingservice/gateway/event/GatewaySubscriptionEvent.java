package com.iqkv.foundation.billingservice.gateway.event;

import java.time.Instant;
import java.util.Map;

/**
 * Gateway-agnostic subscription lifecycle event.
 *
 * <p>Represents subscription creation, updates, and cancellations from any payment gateway.
 */
public record GatewaySubscriptionEvent(
    String eventId,
    String eventType,
    Instant occurredAt,
    String gatewayType,
    String externalSubscriptionId,
    String externalCustomerId,
    String status,
    String planId,
    Long quantity,
    Instant trialStart,
    Instant trialEnd,
    Instant currentPeriodStart,
    Instant currentPeriodEnd,
    boolean cancelAtPeriodEnd,
    Instant canceledAt,
    Map<String, String> metadata
) implements GatewayWebhookEvent {

  public GatewaySubscriptionEvent {
    metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
  }

  /**
   * Determines if this is a subscription creation event.
   */
  public boolean isCreated() {
    return eventType.contains("created");
  }

  /**
   * Determines if this is a subscription update event.
   */
  public boolean isUpdated() {
    return eventType.contains("updated");
  }

  /**
   * Determines if this is a subscription deletion/cancellation event.
   */
  public boolean isDeleted() {
    return eventType.contains("deleted") || eventType.contains("canceled");
  }
}
