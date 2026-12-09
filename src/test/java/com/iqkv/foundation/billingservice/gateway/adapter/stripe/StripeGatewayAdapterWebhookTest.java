/*
 * Copyright 2026 iQKV Foundation Team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.iqkv.foundation.billingservice.gateway.adapter.stripe;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import com.iqkv.foundation.billingservice.gateway.event.GatewaySubscriptionEvent;
import com.iqkv.foundation.billingservice.gateway.event.GatewayWebhookEvent;
import com.iqkv.foundation.billingservice.infrastructure.config.StripeConfigurationProperties;
import com.stripe.net.Webhook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("StripeGatewayAdapter webhook parsing")
class StripeGatewayAdapterWebhookTest {

  private static final String WEBHOOK_SECRET = "whsec_test_secret";

  // The event's api_version ("2025-08-27.basil") differs from the SDK's pinned version, which is
  // exactly the situation that used to fail: getObject() returns empty and the webhook is rejected.
  private static final String SUBSCRIPTION_CREATED_PAYLOAD = """
      {
        "id": "evt_1UkfwkCVlU3NodLkgTFt9Md2",
        "object": "event",
        "api_version": "2025-08-27.basil",
        "created": 1796803793,
        "type": "customer.subscription.created",
        "livemode": false,
        "pending_webhooks": 1,
        "data": {
          "object": {
            "id": "sub_1UkfwjCVlU3NodLkdapdMFYj",
            "object": "subscription",
            "customer": "cus_Vlxi1nZzMkfOiG",
            "status": "active",
            "cancel_at_period_end": false,
            "current_period_start": 1796803791,
            "current_period_end": 1799482191,
            "billing_cycle_anchor": 1796803791,
            "trial_start": null,
            "trial_end": null,
            "canceled_at": null,
            "ended_at": null,
            "metadata": {
              "plan_code": "basic-monthly",
              "tenantKey": "demo0001",
              "planCode": "basic-monthly"
            },
            "items": {
              "object": "list",
              "data": [
                {
                  "id": "si_VmEPpiB7nP2zkH",
                  "object": "subscription_item",
                  "quantity": 1,
                  "price": {
                    "id": "price_1Uk5qKCVlU3NodLkAzAX4aM4",
                    "object": "price"
                  }
                }
              ],
              "has_more": false,
              "total_count": 1
            }
          }
        }
      }
      """;

  // Stripe API 2024-06-20+ moves current_period_start/end to the subscription item.
  // The top-level subscription no longer carries those fields, reproducing the production error.
  private static final String SUBSCRIPTION_CREATED_ITEM_PERIOD_PAYLOAD = """
      {
        "id": "evt_1UkiPNCVlU3NodLkohlFA9PB",
        "object": "event",
        "api_version": "2025-08-27.basil",
        "created": 1796813256,
        "type": "customer.subscription.created",
        "livemode": false,
        "pending_webhooks": 1,
        "data": {
          "object": {
            "id": "sub_1UkiPLCVlU3NodLk37C9RTxY",
            "object": "subscription",
            "customer": "cus_Vlxi1nZzMkfOiG",
            "status": "active",
            "cancel_at_period_end": false,
            "billing_cycle_anchor": 1796813253,
            "trial_start": null,
            "trial_end": null,
            "canceled_at": null,
            "ended_at": null,
            "metadata": {
              "plan_code": "basic-monthly",
              "tenantKey": "demo0001",
              "planCode": "basic-monthly"
            },
            "items": {
              "object": "list",
              "data": [
                {
                  "id": "si_VmGxySttB3JCVD",
                  "object": "subscription_item",
                  "quantity": 1,
                  "current_period_start": 1796813253,
                  "current_period_end": 1799491653,
                  "price": {
                    "id": "price_1Uk5qKCVlU3NodLkAzAX4aM4",
                    "object": "price"
                  }
                }
              ],
              "has_more": false,
              "total_count": 1
            }
          }
        }
      }
      """;

  private static StripeGatewayAdapter adapter() {
    return new StripeGatewayAdapter(
        new StripeConfigurationProperties("sk_test_dummy", WEBHOOK_SECRET, "https://example.test/portal"));
  }

  private static String signedHeader(final String payload) throws Exception {
    final long timestamp = Webhook.Util.getTimeNow();
    final String signature = Webhook.Util.computeHmacSha256(WEBHOOK_SECRET, timestamp + "." + payload);
    return "t=" + timestamp + ",v1=" + signature;
  }

  @Test
  @DisplayName("Should parse a subscription event whose api_version differs from the SDK's pinned version")
  void shouldParseSubscriptionEventWithMismatchedApiVersion() throws Exception {
    // Act
    final var event = adapter().verifyAndParseWebhookEvent(
        SUBSCRIPTION_CREATED_PAYLOAD, signedHeader(SUBSCRIPTION_CREATED_PAYLOAD));

    // Assert
    assertThat(event).isPresent();
    final GatewayWebhookEvent webhookEvent = event.get();
    assertThat(webhookEvent).isInstanceOf(GatewaySubscriptionEvent.class);

    final GatewaySubscriptionEvent subscription = (GatewaySubscriptionEvent) webhookEvent;
    assertThat(subscription.eventId()).isEqualTo("evt_1UkfwkCVlU3NodLkgTFt9Md2");
    assertThat(subscription.eventType()).isEqualTo("customer.subscription.created");
    assertThat(subscription.gatewayType()).isEqualTo("STRIPE");
    assertThat(subscription.externalSubscriptionId()).isEqualTo("sub_1UkfwjCVlU3NodLkdapdMFYj");
    assertThat(subscription.externalCustomerId()).isEqualTo("cus_Vlxi1nZzMkfOiG");
    assertThat(subscription.status()).isEqualTo("active");
    assertThat(subscription.planId()).isEqualTo("price_1Uk5qKCVlU3NodLkAzAX4aM4");
    assertThat(subscription.quantity()).isEqualTo(1L);
    assertThat(subscription.metadata())
        .containsEntry("planCode", "basic-monthly")
        .containsEntry("tenantKey", "demo0001");
  }

  @Test
  @DisplayName("Should read currentPeriodEnd from subscription item when top-level field is absent (Stripe API 2024-06-20+)")
  void shouldReadCurrentPeriodEndFromSubscriptionItem() throws Exception {
    // Arrange — this payload matches the production event that caused the NOT NULL violation:
    // top-level subscription has no current_period_end; the item carries it instead.
    final var event = adapter().verifyAndParseWebhookEvent(
        SUBSCRIPTION_CREATED_ITEM_PERIOD_PAYLOAD, signedHeader(SUBSCRIPTION_CREATED_ITEM_PERIOD_PAYLOAD));

    // Act
    assertThat(event).isPresent();
    final GatewaySubscriptionEvent subscription = (GatewaySubscriptionEvent) event.get();

    // Assert — currentPeriodEnd must come from the item, not be null
    assertThat(subscription.currentPeriodEnd())
        .isNotNull()
        .isEqualTo(Instant.ofEpochSecond(1799491653L));
    assertThat(subscription.currentPeriodStart())
        .isNotNull()
        .isEqualTo(Instant.ofEpochSecond(1796813253L));
    assertThat(subscription.externalSubscriptionId()).isEqualTo("sub_1UkiPLCVlU3NodLk37C9RTxY");
  }
}
