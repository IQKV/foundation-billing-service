package com.iqkv.foundation.billingservice.infrastructure.security;

/**
 * JWT claim name constants used by the billing service.
 *
 * <p>These claims are issued by the IAM service ({@code foundation-iam-service}) and consumed
 * here for tenant ownership enforcement and user identification.
 *
 * <p>Only the claims actually read by this service are declared here.
 * The authoritative full list lives in {@code JwtClaimNames} inside {@code foundation-iam-service}.
 */
public final class JwtClaimNames {

  /**
   * Tenant key (8-character NanoID).
   * Used to enforce that a caller can only access resources belonging to their own tenant.
   * Absent on platform-admin tokens — those operate cross-tenant.
   */
  public static final String TENANT_ID = "tenant_id";

  /**
   * Unique user identifier (UUID string).
   * Used to identify the subscription subject when creating or querying subscriptions.
   */
  public static final String USER_ID = "user_id";

  /**
   * Granted authority strings, e.g. {@code ["ROLE_USER", "TENANT_OWNER"]}.
   * Mapped to Spring Security {@code GrantedAuthority} instances by the
   * {@code JwtAuthenticationConverter}.
   */
  public static final String AUTHORITIES = "authorities";

  private JwtClaimNames() {
  }
}
