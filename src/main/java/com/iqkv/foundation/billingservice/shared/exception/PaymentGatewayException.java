package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when a call to the payment gateway (Stripe) fails.
 * Mapped to HTTP 502 Bad Gateway by the global exception handler.
 */
public class PaymentGatewayException extends BillingServiceException {

  public PaymentGatewayException(final String message) {
    super(message);
  }

  public PaymentGatewayException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
