package com.iqkv.foundation.billingservice.gateway.event;

import java.time.Instant;

/**
 * Gateway-agnostic payment failure event.
 *
 * <p>Represents failed invoice payments from any payment gateway.
 */
public record GatewayPaymentFailureEvent(
    String eventId,
    String eventType,
    Instant occurredAt,
    String gatewayType,
    String externalInvoiceId,
    String externalCustomerId,
    String externalSubscriptionId,
    Long amountDue,
    String currency,
    String failureReason
) implements GatewayWebhookEvent {
}
