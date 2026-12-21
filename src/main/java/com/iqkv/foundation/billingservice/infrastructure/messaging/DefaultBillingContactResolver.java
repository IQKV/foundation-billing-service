package com.iqkv.foundation.billingservice.infrastructure.messaging;

import com.iqkv.foundation.billingservice.infrastructure.config.BillingConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Default implementation of {@link BillingContactResolver}.
 *
 * <p>Applies the following fallback chain:
 * <ol>
 *   <li>{@code ownerEmail} from the event, if present and non-blank</li>
 *   <li>{@code iqkv.billing.default-contact-email} configuration property, if set and non-blank</li>
 *   <li>{@code null} — allows Stripe customer creation with no email</li>
 * </ol>
 */
@Component
public class DefaultBillingContactResolver implements BillingContactResolver {

  private final BillingConfigurationProperties billingProps;

  public DefaultBillingContactResolver(final BillingConfigurationProperties billingProps) {
    this.billingProps = billingProps;
  }

  @Override
  public String resolveBillingContact(final TenantEvent event) {
    // Priority 1: ownerEmail from the event
    final String ownerEmail = event.getOwnerEmail();
    if (ownerEmail != null && !ownerEmail.isBlank()) {
      return ownerEmail;
    }

    // Priority 2: configured default contact email
    final String defaultEmail = billingProps.defaultContactEmail();
    if (defaultEmail != null && !defaultEmail.isBlank()) {
      return defaultEmail;
    }

    // Priority 3: null — Stripe customer creation proceeds without email
    return null;
  }
}
