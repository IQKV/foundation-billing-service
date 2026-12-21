package com.iqkv.foundation.billingservice.infrastructure.config;

import jakarta.validation.constraints.NotBlank;

import com.iqkv.foundation.billingservice.gateway.GatewayType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for the Lemon Squeezy payment gateway.
 *
 * <p>Bound from {@code iqkv.lemon-squeezy.*} in YAML. The record is only registered
 * when the active gateway is {@link GatewayType#LEMON_SQUEEZY} (enforced by
 * {@link ConditionalOnGateway}).
 *
 * <p>Required environment variables when using Lemon Squeezy:
 * <ul>
 *   <li>{@code LEMON_SQUEEZY_API_KEY} — API key from the LS dashboard</li>
 *   <li>{@code LEMON_SQUEEZY_STORE_ID} — numeric store ID from the LS dashboard</li>
 *   <li>{@code LEMON_SQUEEZY_WEBHOOK_SECRET} — signing secret configured per webhook endpoint</li>
 *   <li>{@code LEMON_SQUEEZY_PORTAL_RETURN_URL} — redirect URL after the customer leaves the portal</li>
 * </ul>
 */
@Validated
@ConditionalOnGateway(GatewayType.LEMON_SQUEEZY)
@ConfigurationProperties(prefix = "iqkv.lemon-squeezy")
public record LemonSqueezyConfigurationProperties(
    @NotBlank String apiKey,
    @NotBlank String storeId,
    @NotBlank String webhookSecret,
    @NotBlank String portalReturnUrl
) {
}
