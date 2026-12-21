package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when publishing a domain event to the message broker fails.
 * Mapped to HTTP 503 Service Unavailable by the global exception handler.
 */
public class MessagingException extends BillingServiceException {

  public MessagingException(final String message) {
    super(message);
  }

  public MessagingException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
