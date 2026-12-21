package com.iqkv.foundation.billingservice.shared.exception;

public class TenantContextMismatchException extends RuntimeException {

  public TenantContextMismatchException(final String message) {
    super(message);
  }
}
