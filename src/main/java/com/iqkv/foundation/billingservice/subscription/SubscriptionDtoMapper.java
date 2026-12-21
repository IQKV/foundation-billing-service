package com.iqkv.foundation.billingservice.subscription;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Maps {@link Subscription} domain objects to API response DTOs.
 */
public final class SubscriptionDtoMapper {

  private SubscriptionDtoMapper() {
  }

  /**
   * Maps a {@link Subscription} to the slim self-service {@link SubscriptionDtos.SubscriptionResponse}.
   * Used by {@code SubscriptionRestResource} (tenant-scoped surface).
   *
   * @param subscription the domain subscription
   * @param planCode     resolved planCode from the plan catalog; null when no matching plan found
   */
  public static SubscriptionDtos.SubscriptionResponse toResponse(final Subscription subscription,
                                                                  final String planCode) {
    return new SubscriptionDtos.SubscriptionResponse(
        subscription.getId(),
        subscription.getTenantKey(),
        subscription.getExternalSubscriptionId(),
        subscription.getExternalCustomerId(),
        subscription.getStatus(),
        subscription.getPlanId(),
        planCode,
        subscription.getQuantity(),
        subscription.getTrialStart(),
        subscription.getTrialEnd(),
        subscription.isInTrial(),
        computeTrialDaysLeft(subscription.getTrialEnd()),
        subscription.getCurrentPeriodStart(),
        subscription.getCurrentPeriodEnd(),
        subscription.isCancelAtPeriodEnd(),
        subscription.getCanceledAt(),
        subscription.getGatewayType(),
        subscription.getExternalOrderId(),
        subscription.getGracePeriodEnd(),
        subscription.isInGracePeriod(),
        subscription.getPaymentRetryCount());
  }

  /**
   * Convenience overload without planCode resolution — used by admin endpoints and list queries
   * where catalog lookup per row would be expensive.
   */
  public static SubscriptionDtos.SubscriptionResponse toResponse(final Subscription subscription) {
    return toResponse(subscription, null);
  }

  /**
   * Maps a {@link Subscription} to the rich {@link SubscriptionDtos.AdminSubscriptionResponse}.
   * Used by {@code SubscriptionAdminRestResource} (PLATFORM_ADMIN surface).
   */
  public static SubscriptionDtos.AdminSubscriptionResponse toAdminResponse(final Subscription subscription) {
    return new SubscriptionDtos.AdminSubscriptionResponse(
        subscription.getId(),
        subscription.getTenantKey(),
        subscription.getExternalSubscriptionId(),
        subscription.getExternalCustomerId(),
        subscription.getStatus(),
        subscription.getPlanId(),
        subscription.getQuantity(),
        subscription.getTrialStart(),
        subscription.getTrialEnd(),
        subscription.isInTrial(),
        computeTrialDaysLeft(subscription.getTrialEnd()),
        subscription.getCurrentPeriodStart(),
        subscription.getCurrentPeriodEnd(),
        subscription.isCancelAtPeriodEnd(),
        subscription.getCanceledAt(),
        subscription.getSubjectType(),
        subscription.getSubjectKey(),
        subscription.getGatewayType(),
        subscription.getExternalOrderId(),
        subscription.getGracePeriodEnd(),
        subscription.getSuspendedAt(),
        subscription.isInGracePeriod(),
        subscription.getPaymentRetryCount(),
        subscription.getCreatedAt(),
        subscription.getUpdatedAt());
  }

  private static Long computeTrialDaysLeft(Instant trialEnd) {
    if (trialEnd == null) {
      return null;
    }
    final var now = Instant.now();
    if (now.isAfter(trialEnd)) {
      return 0L;
    }
    return ChronoUnit.DAYS.between(now, trialEnd);
  }
}
