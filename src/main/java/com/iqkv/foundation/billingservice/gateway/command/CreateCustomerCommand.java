package com.iqkv.foundation.billingservice.gateway.command;

import java.util.Map;

/**
 * Gateway-agnostic command for creating a customer in a payment gateway.
 *
 * @param name     customer name (required)
 * @param email    customer email (optional, may be null in single-tenant mode)
 * @param metadata additional metadata to attach to the customer
 */
public record CreateCustomerCommand(
    String name,
    String email,
    Map<String, String> metadata
) {
  public CreateCustomerCommand {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Customer name is required");
    }
    metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
  }
}
