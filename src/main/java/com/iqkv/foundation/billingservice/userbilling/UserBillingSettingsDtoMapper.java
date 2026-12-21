package com.iqkv.foundation.billingservice.userbilling;

import com.iqkv.foundation.billingservice.settings.BillingSettingsDtos;

/**
 * Maps {@link UserBillingSettings} domain objects to API response DTOs.
 */
public final class UserBillingSettingsDtoMapper {

  private UserBillingSettingsDtoMapper() {
  }

  public static BillingSettingsDtos.BillingSettingsResponse toResponse(final UserBillingSettings settings) {
    return new BillingSettingsDtos.BillingSettingsResponse(
        settings.getId(),
        null, // tenantKey is not applicable for user billing settings
        settings.getBillingEmail(),
        settings.getCompanyName(),
        settings.getBillingAddress(),
        settings.getTaxId(),
        settings.getTaxIdType(),
        settings.getCurrency(),
        settings.getGatewayType(),
        settings.getCreatedAt() != null ? settings.getCreatedAt().toInstant(java.time.ZoneOffset.UTC) : null,
        settings.getUpdatedAt() != null ? settings.getUpdatedAt().toInstant(java.time.ZoneOffset.UTC) : null
    );
  }
}
