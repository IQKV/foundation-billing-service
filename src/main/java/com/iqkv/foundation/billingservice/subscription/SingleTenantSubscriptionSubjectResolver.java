package com.iqkv.foundation.billingservice.subscription;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * {@link SubscriptionSubjectResolver} for {@code SINGLE_TENANT} mode.
 * Subscriptions are scoped to the individual user: {@code subject_type = USER}, {@code subject_key = userId}.
 */
@Component
@ConditionalOnProperty(name = "iqkv.platform.rollout-mode", havingValue = "SINGLE_TENANT")
public class SingleTenantSubscriptionSubjectResolver implements SubscriptionSubjectResolver {

  @Override
  public SubscriptionSubject resolveSubject(final String tenantKey, final UUID userId) {
    return new SubscriptionSubject(SubjectType.USER, userId.toString());
  }
}
