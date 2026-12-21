package com.iqkv.foundation.billingservice.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "iqkv.messaging")
public record MessagingConfigurationProperties(
    @Valid @NotNull Rabbitmq rabbitmq
) {
  public record Rabbitmq(
      boolean enabled
  ) {
  }
}
