package com.iqkv.foundation.billingservice.plan;

import com.iqkv.foundation.billingservice.subscription.SubjectType;

/**
 * Validates that a plan is eligible for assignment to the given subscription subject type.
 *
 * <p>A plan is eligible when its {@code scope} matches the active {@link SubjectType}
 * (e.g. a {@code TENANT}-scoped plan can only be assigned to a {@code TENANT} subject).
 */
public interface PlanEligibilityPolicy {

  /**
   * Validates that the plan identified by {@code planCode} is eligible for the given
   * {@code subjectType}.
   *
   * @param planCode    the plan code to validate
   * @param subjectType the active subscription subject type (TENANT or USER)
   * @throws PlanNotFoundException      if no plan with the given {@code planCode} exists
   * @throws PlanScopeMismatchException if the plan's scope does not match {@code subjectType}
   */
  void validatePlanEligibility(String planCode, SubjectType subjectType);
}
