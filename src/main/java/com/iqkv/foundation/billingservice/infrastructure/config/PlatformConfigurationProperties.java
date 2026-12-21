package com.iqkv.foundation.billingservice.infrastructure.config;

import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for platform-wide settings.
 * These settings must be consistent across all core services (IAM, Billing, Gateway).
 */
@Validated
@ConfigurationProperties(prefix = "iqkv.platform")
public record PlatformConfigurationProperties(
    @NotNull RolloutMode rolloutMode,
    String platformWorkspaceKey
) {

  /**
   * Default tenant key of the hidden platform "personal workspace".
   * In {@code MULTI_TENANT} mode a caller whose token is scoped to this workspace is billed
   * as an individual (subject_type=USER), which enables personal subscriptions without an organization.
   */
  public static final String DEFAULT_PLATFORM_WORKSPACE_KEY = "platform";

  public PlatformConfigurationProperties {
    if (platformWorkspaceKey == null || platformWorkspaceKey.isBlank()) {
      platformWorkspaceKey = DEFAULT_PLATFORM_WORKSPACE_KEY;
    }
  }

  /**
   * Returns the rollout mode as a string value.
   * Useful for logging and external API responses.
   */
  public String getRolloutModeValue() {
    return rolloutMode.name();
  }

  public boolean isSingleTenant() {
    return rolloutMode == RolloutMode.SINGLE_TENANT;
  }

  public boolean isMultiTenant() {
    return rolloutMode == RolloutMode.MULTI_TENANT;
  }
}
