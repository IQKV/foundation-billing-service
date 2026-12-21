package com.iqkv.foundation.billingservice.gateway.command;

import java.util.Map;

/**
 * Gateway-agnostic command for creating a checkout session.
 *
 * @param customerId          external customer ID (required)
 * @param priceId             external price ID (required)
 * @param successUrl          URL to redirect to after successful payment (required)
 * @param cancelUrl           URL to redirect to after cancelled payment (required)
 * @param trialPeriodDays     number of trial days (optional)
 * @param quantity            quantity of the item (optional)
 * @param allowPromotionCodes whether to allow promotion codes (optional)
 * @param metadata            additional metadata to attach to the session
 */
public record CreateCheckoutSessionCommand(
    String customerId,
    String priceId,
    String successUrl,
    String cancelUrl,
    Integer trialPeriodDays,
    Long quantity,
    Boolean allowPromotionCodes,
    Map<String, String> metadata
) {
  public CreateCheckoutSessionCommand {
    if (customerId == null || customerId.isBlank()) {
      throw new IllegalArgumentException("Customer ID is required");
    }
    if (priceId == null || priceId.isBlank()) {
      throw new IllegalArgumentException("Price ID is required");
    }
    if (successUrl == null || successUrl.isBlank()) {
      throw new IllegalArgumentException("Success URL is required");
    }
    if (cancelUrl == null || cancelUrl.isBlank()) {
      throw new IllegalArgumentException("Cancel URL is required");
    }
    metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
  }
}
