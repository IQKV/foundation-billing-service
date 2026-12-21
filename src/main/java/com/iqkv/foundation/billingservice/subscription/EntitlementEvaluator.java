package com.iqkv.foundation.billingservice.subscription;

import java.util.Optional;

/**
 * Evaluates active subscription entitlements for a given subject.
 *
 * <p>Queries the local subscription cache by {@code (subject_type, subject_key)} and
 * enriches the result with plan feature data from the plan catalog.
 */
public interface EntitlementEvaluator {

  /**
   * Evaluates the entitlements for the given subscription subject.
   *
   * @param subject the subscription subject (type + key)
   * @return the entitlement details if an active subscription exists, or empty
   */
  Optional<EntitlementDetails> evaluateEntitlements(SubscriptionSubject subject);
}
