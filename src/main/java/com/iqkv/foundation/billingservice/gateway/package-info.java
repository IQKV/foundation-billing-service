/**
 * Payment gateway abstraction layer (Strategy pattern + Hexagonal Architecture).
 *
 * <p>This package provides a gateway-agnostic interface for payment operations,
 * allowing the billing service to support multiple payment providers (Stripe, PayPal, etc.)
 * without coupling business logic to specific gateway implementations.
 *
 * <h2>Package Structure:</h2>
 * <ul>
 *   <li>{@code port} - Port interfaces defining gateway contracts</li>
 *   <li>{@code event} - Gateway-agnostic webhook event models</li>
 *   <li>{@code command} - Gateway-agnostic command models</li>
 * </ul>
 *
 * <h2>Design Pattern:</h2>
 * <p>Combines Strategy pattern (multiple gateway implementations) with Hexagonal Architecture
 * (ports and adapters). The domain layer depends on {@link com.iqkv.foundation.billingservice.gateway.port.PaymentGatewayPort},
 * while infrastructure provides concrete adapters (e.g., {@code StripeGatewayAdapter}).
 */

package com.iqkv.foundation.billingservice.gateway;
