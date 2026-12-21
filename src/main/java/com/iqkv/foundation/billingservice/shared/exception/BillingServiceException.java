package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Abstract base for all billing-service domain exceptions.
 * Subclasses map to specific HTTP status codes via {@link GlobalExceptionHandler}.
 */
public abstract class BillingServiceException extends RuntimeException {

  protected BillingServiceException(final String message) {
    super(message);
  }

  protected BillingServiceException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
