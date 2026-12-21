package com.iqkv.foundation.billingservice.subscription;

import java.time.Instant;

import com.iqkv.foundation.billingservice.plan.PlanEntitlement;

/**
 * Represents the entitlement details derived from an active subscription.
 *
 * @param subject          the subscription subject (type + key)
 * @param planCode         the human-readable plan code (e.g. {@code "pro-monthly"})
 * @param status           the subscription status (active, trialing, past_due, etc.)
 * @param currentPeriodEnd when the current billing vperiod ends
 * @param gracePeriodEnd   the grace period deadline for a past_due subscription; null when not in grace
 * @param inGracePeriod    true when the subscription is past_due within its grace window
 * @param planEntitlement  the typed feature set for the active plan; never {@code null}
 */
public record EntitlementDetails(
    SubscriptionSubject subject,
    String planCode,
    String status,
    Instant currentPeriodEnd,
    Instant gracePeriodEnd,
    boolean inGracePeriod,
    PlanEntitlement planEntitlement
) {
}
