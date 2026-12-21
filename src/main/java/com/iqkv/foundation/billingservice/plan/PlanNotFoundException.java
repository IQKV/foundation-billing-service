package com.iqkv.foundation.billingservice.plan;

import com.iqkv.foundation.billingservice.shared.exception.ResourceNotFoundException;

/**
 * Thrown when a plan with the given {@code planCode} does not exist in the catalog.
 * Mapped to HTTP 404 by the global exception handler via {@link ResourceNotFoundException}.
 */
public class PlanNotFoundException extends ResourceNotFoundException {

  public PlanNotFoundException(final String planCode) {
    super("Plan not found: planCode=" + planCode);
  }
}
