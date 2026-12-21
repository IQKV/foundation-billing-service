package com.iqkv.foundation.billingservice.gateway.event;

import java.time.Instant;

/**
 * Gateway-agnostic refund event.
 *
 * <p>Represents refund events from any payment gateway.
 */
public record GatewayRefundEvent(
    String eventId,
    String eventType,
    Instant occurredAt,
    String gatewayType,
    String externalRefundId,
    String externalPaymentId,
    String externalCustomerId,
    Long amountRefunded,
    String currency,
    String status
) implements GatewayWebhookEvent {
}
