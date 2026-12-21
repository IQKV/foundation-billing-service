package com.iqkv.foundation.billingservice.gateway.command;

import java.util.Map;

/**
 * Gateway-agnostic command for updating a subscription.
 *
 * @param subscriptionId    external subscription ID (required)
 * @param priceId           new price ID (optional, for upgrades/downgrades)
 * @param quantity          new quantity (optional)
 * @param prorationBehavior how to handle proration (optional)
 * @param metadata          additional metadata to attach to the subscription
 */
public record UpdateSubscriptionCommand(
    String subscriptionId,
    String priceId,
    Long quantity,
    String prorationBehavior,
    Map<String, String> metadata
) {
  public UpdateSubscriptionCommand {
    if (subscriptionId == null || subscriptionId.isBlank()) {
      throw new IllegalArgumentException("Subscription ID is required");
    }
    metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
  }
}
