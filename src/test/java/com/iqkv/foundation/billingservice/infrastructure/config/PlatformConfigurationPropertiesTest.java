package com.iqkv.foundation.billingservice.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PlatformConfigurationProperties Unit Tests")
class PlatformConfigurationPropertiesTest {

  @Test
  @DisplayName("Should create properties with MULTI_TENANT mode")
  void shouldCreatePropertiesWithMultiTenantMode() {
    // Arrange & Act
    final var properties = new PlatformConfigurationProperties(RolloutMode.MULTI_TENANT, null);

    // Assert
    assertThat(properties.rolloutMode()).isEqualTo(RolloutMode.MULTI_TENANT);
    assertThat(properties.getRolloutModeValue()).isEqualTo("MULTI_TENANT");
    assertThat(properties.platformWorkspaceKey()).isEqualTo("platform");
  }

  @Test
  @DisplayName("Should create properties with SINGLE_TENANT mode")
  void shouldCreatePropertiesWithSingleTenantMode() {
    // Arrange & Act
    final var properties = new PlatformConfigurationProperties(RolloutMode.SINGLE_TENANT, null);

    // Assert
    assertThat(properties.rolloutMode()).isEqualTo(RolloutMode.SINGLE_TENANT);
    assertThat(properties.getRolloutModeValue()).isEqualTo("SINGLE_TENANT");
  }

  @Test
  @DisplayName("Should support record equality")
  void shouldSupportRecordEquality() {
    // Arrange
    final var properties1 = new PlatformConfigurationProperties(RolloutMode.MULTI_TENANT, "platform");
    final var properties2 = new PlatformConfigurationProperties(RolloutMode.MULTI_TENANT, "platform");

    // Assert
    assertThat(properties1).isEqualTo(properties2);
    assertThat(properties1.hashCode()).isEqualTo(properties2.hashCode());
  }

  @Test
  @DisplayName("Should have meaningful toString")
  void shouldHaveMeaningfulToString() {
    // Arrange
    final var properties = new PlatformConfigurationProperties(RolloutMode.MULTI_TENANT, "platform");

    // Act
    final String toString = properties.toString();

    // Assert
    assertThat(toString).contains("PlatformConfigurationProperties");
    assertThat(toString).contains("MULTI_TENANT");
  }
}
