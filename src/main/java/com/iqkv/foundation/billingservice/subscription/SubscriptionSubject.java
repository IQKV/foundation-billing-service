package com.iqkv.foundation.billingservice.subscription;

/**
 * Represents the resolved subject of a subscription operation.
 *
 * <p>In {@code MULTI_TENANT} mode the subject is the tenant:
 * {@code type = TENANT}, {@code key = tenantKey}.
 *
 * <p>In {@code SINGLE_TENANT} mode the subject is the individual user:
 * {@code type = USER}, {@code key = userId.toString()}.
 *
 * @param type the subject type (TENANT or USER)
 * @param key  the subject identifier (tenantKey or userId string)
 */
public record SubscriptionSubject(SubjectType type, String key) {
}
