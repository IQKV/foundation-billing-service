package com.iqkv.foundation.billingservice.gateway.event;

import java.time.Instant;

/**
 * Gateway-agnostic webhook event interface.
 *
 * <p>All payment gateway webhook events are normalized to this interface,
 * allowing business logic to remain independent of specific gateway implementations.
 *
 * <p>Sealed interface with three permitted subtypes:
 * <ul>
 *   <li>{@link GatewaySubscriptionEvent} - subscription lifecycle events</li>
 *   <li>{@link GatewayInvoiceEvent} - invoice payment events</li>
 *   <li>{@link GatewayPaymentFailureEvent} - payment failure events</li>
 * </ul>
 */
public sealed interface GatewayWebhookEvent
    permits GatewaySubscriptionEvent, GatewayInvoiceEvent, GatewayPaymentFailureEvent, GatewayRefundEvent {

  /**
   * Unique event identifier from the payment gateway.
   */
  String eventId();

  /**
   * Gateway-specific event type (e.g., "customer.subscription.created").
   */
  String eventType();

  /**
   * Timestamp when the event occurred.
   */
  Instant occurredAt();

  /**
   * Gateway type (e.g., "STRIPE", "LEMON_SQUEEZY") that generated this event.
   */
  default String gatewayType() {
    return "UNKNOWN";
  }
}
