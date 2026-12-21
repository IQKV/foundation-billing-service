package com.iqkv.foundation.billingservice.infrastructure.messaging;

/**
 * Resolves the billing contact email for a tenant.created event using a fallback chain.
 *
 * <p>Fallback order:
 * <ol>
 *   <li>{@code ownerEmail} from the event, if present and non-blank</li>
 *   <li>{@code iqkv.billing.default-contact-email} configuration property, if set</li>
 *   <li>{@code null} — Stripe customer creation proceeds without an email</li>
 * </ol>
 */
public interface BillingContactResolver {

  /**
   * Resolves the billing contact email for the given tenant event.
   *
   * @param event the tenant.created event
   * @return the resolved email, or {@code null} if no email is available
   */
  String resolveBillingContact(TenantEvent event);
}
