package com.iqkv.foundation.billingservice.infrastructure.config;

import jakarta.validation.constraints.NotNull;

import com.iqkv.foundation.billingservice.gateway.GatewayType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for payment gateway selection.
 *
 * <p>Determines which payment gateway adapter is active at runtime.
 * Currently only {@link GatewayType#STRIPE} is implemented.
 *
 * <p>Example configuration:
 * <pre>
 * iqkv:
 *   payment:
 *     gateway:
 *       type: STRIPE
 * </pre>
 */
@Validated
@ConfigurationProperties(prefix = "iqkv.payment.gateway")
public record PaymentGatewayConfigurationProperties(
    @NotNull GatewayType type
) {
}
