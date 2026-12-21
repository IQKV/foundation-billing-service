package com.iqkv.foundation.billingservice.plan;

import com.iqkv.foundation.billingservice.shared.exception.BillingServiceException;
import com.iqkv.foundation.billingservice.subscription.SubjectType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a plan's {@code scope} does not match the active subscription subject type.
 *
 * <p>For example, assigning a {@code TENANT}-scoped plan to a {@code USER} subject
 * (or vice versa) in the wrong rollout mode will trigger this exception.
 *
 * <p>Mapped to HTTP 422 Unprocessable Entity.
 */
@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class PlanScopeMismatchException extends BillingServiceException {

  public PlanScopeMismatchException(final String planCode, final SubjectType subjectType) {
    super("Plan '" + planCode + "' scope does not match subject type '" + subjectType.name() + "'");
  }
}
