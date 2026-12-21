package com.iqkv.foundation.billingservice.subscription;

import java.util.UUID;

/**
 * Resolves the subscription subject based on the active platform rollout mode.
 *
 * <ul>
 *   <li>In {@code MULTI_TENANT} mode: subject is {@code TENANT / tenantKey}</li>
 *   <li>In {@code SINGLE_TENANT} mode: subject is {@code USER / userId.toString()}</li>
 * </ul>
 */
public interface SubscriptionSubjectResolver {

  /**
   * Resolves the subscription subject for the given request context.
   *
   * @param tenantKey the tenant key from the request context (may be null in single-tenant mode)
   * @param userId    the user ID from the JWT claims
   * @return the resolved {@link SubscriptionSubject}
   */
  SubscriptionSubject resolveSubject(String tenantKey, UUID userId);
}
