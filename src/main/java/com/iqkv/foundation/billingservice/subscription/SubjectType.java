package com.iqkv.foundation.billingservice.subscription;

/**
 * Identifies the entity to which a subscription is bound.
 *
 * <ul>
 *   <li>{@code TENANT} — subscription is scoped to a tenant (used in {@code MULTI_TENANT} mode)</li>
 *   <li>{@code USER}   — subscription is scoped to an individual user (used in {@code SINGLE_TENANT} mode)</li>
 * </ul>
 */
public enum SubjectType {
  TENANT,
  USER
}
