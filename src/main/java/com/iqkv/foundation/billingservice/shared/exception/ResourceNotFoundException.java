package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when a requested resource (billing settings, subscription) does not exist.
 * Mapped to HTTP 404 by the global exception handler.
 */
public class ResourceNotFoundException extends BillingServiceException {

  public ResourceNotFoundException(final String message) {
    super(message);
  }

  public ResourceNotFoundException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
