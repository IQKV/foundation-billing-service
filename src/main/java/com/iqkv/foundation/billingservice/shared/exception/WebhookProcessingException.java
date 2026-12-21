package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when a payment gateway webhook event cannot be verified or processed — e.g. an
 * invalid signature, a deserialization failure or missing required metadata.
 * Mapped to HTTP 400 Bad Request by the global exception handler, which exposes the
 * rejection reason in an RFC 7807 {@code application/problem+json} response body.
 */
public class WebhookProcessingException extends BillingServiceException {

  public WebhookProcessingException(final String message) {
    super(message);
  }

  public WebhookProcessingException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
