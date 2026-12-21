package com.iqkv.foundation.billingservice.gateway.command;

import java.util.Map;

/**
 * Gateway-agnostic command for creating a refund.
 *
 * @param paymentId          external payment ID (PaymentIntent ID or Charge ID) (required)
 * @param externalCustomerId external customer ID (optional, used for ownership verification)
 * @param amount             amount to refund in cents (optional, null for full refund)
 * @param reason             reason for refund (optional)
 * @param metadata           additional metadata to attach to the refund
 */
public record CreateRefundCommand(
    String paymentId,
    String externalCustomerId,
    Long amount,
    String reason,
    Map<String, String> metadata
) {
  public CreateRefundCommand {
    if (paymentId == null || paymentId.isBlank()) {
      throw new IllegalArgumentException("Payment ID is required");
    }
    metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
  }

  public CreateRefundCommand(final String paymentId, final Long amount, final String reason,
                             final Map<String, String> metadata) {
    this(paymentId, null, amount, reason, metadata);
  }
}
