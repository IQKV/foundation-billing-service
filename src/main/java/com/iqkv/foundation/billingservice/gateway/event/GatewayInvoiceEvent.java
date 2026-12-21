package com.iqkv.foundation.billingservice.gateway.event;

import java.time.Instant;

/**
 * Gateway-agnostic invoice payment success event.
 *
 * <p>Represents successful invoice payments from any payment gateway.
 */
public record GatewayInvoiceEvent(
    String eventId,
    String eventType,
    Instant occurredAt,
    String gatewayType,
    String externalInvoiceId,
    String externalCustomerId,
    String externalSubscriptionId,
    String externalOrderId,
    Long amountPaid,
    Long amountDue,
    String currency
) implements GatewayWebhookEvent {
}
