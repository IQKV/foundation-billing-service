package com.iqkv.foundation.billingservice.settings;

/**
 * Maps {@link BillingSettings} domain objects to API response DTOs.
 */
public final class BillingSettingsDtoMapper {

  private BillingSettingsDtoMapper() {
  }

  public static BillingSettingsDtos.BillingSettingsResponse toResponse(final BillingSettings settings) {
    return new BillingSettingsDtos.BillingSettingsResponse(
        settings.getId(),
        settings.getTenantKey(),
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

  public static BillingSettingsDtos.AdminBillingSettingsResponse toAdminResponse(final BillingSettings settings) {
    return new BillingSettingsDtos.AdminBillingSettingsResponse(
        settings.getId(),
        settings.getTenantKey(),
        settings.getExternalCustomerId(),
        settings.getBillingEmail(),
        settings.getCompanyName(),
        settings.getBillingAddress(),
        settings.getTaxId(),
        settings.getTaxIdType(),
        settings.getCurrency(),
        settings.getProfileOwnerId(),
        settings.getGatewayType(),
        settings.getCreatedAt() != null ? settings.getCreatedAt().toInstant(java.time.ZoneOffset.UTC) : null,
        settings.getUpdatedAt() != null ? settings.getUpdatedAt().toInstant(java.time.ZoneOffset.UTC) : null
    );
  }
}
