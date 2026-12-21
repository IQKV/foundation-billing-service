package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when attempting to create a resource that already exists.
 * Mapped to HTTP 409 Conflict by the global exception handler.
 */
public class DuplicateResourceException extends BillingServiceException {

  public DuplicateResourceException(final String message) {
    super(message);
  }

  public DuplicateResourceException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
