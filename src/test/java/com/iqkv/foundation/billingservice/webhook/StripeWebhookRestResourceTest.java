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

package com.iqkv.foundation.billingservice.webhook;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import com.iqkv.foundation.billingservice.gateway.adapter.stripe.StripeGatewayAdapter;
import com.iqkv.foundation.billingservice.gateway.event.GatewaySubscriptionEvent;
import com.iqkv.foundation.billingservice.shared.exception.WebhookProcessingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Verifies the Stripe webhook endpoint exposes the rejection reason instead of an empty 400 body.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StripeWebhookRestResourceTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private StripeGatewayAdapter stripeGatewayAdapter;

  @MockitoBean
  private WebhookProcessingService webhookProcessingService;

  @Test
  @DisplayName("Returns 400 with the rejection reason when the webhook is rejected")
  void exposesRejectionReason() throws Exception {
    when(stripeGatewayAdapter.verifyAndParseWebhookEvent(anyString(), anyString()))
        .thenThrow(new WebhookProcessingException("Invalid Stripe webhook signature"));

    mockMvc.perform(post("/api/v1/billing/webhooks/stripe")
            .header("Stripe-Signature", "t=1,v1=bad")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsString("Invalid Stripe webhook signature")))
        .andExpect(content().string(containsString("Bad Request")));
  }

  @Test
  @DisplayName("Returns 500 with JSON body when a platform error occurs during processing")
  void exposesPlatformError() throws Exception {
    final GatewaySubscriptionEvent event = new GatewaySubscriptionEvent(
        "evt_err", "customer.subscription.created", java.time.Instant.now(), "STRIPE",
        "sub_err", "cus_err", "active", "price_err", 1L,
        null, null, java.time.Instant.now(), java.time.Instant.now().plusSeconds(2592000),
        false, null, java.util.Map.of("tenantKey", "demo0001")
    );
    when(stripeGatewayAdapter.verifyAndParseWebhookEvent(anyString(), anyString()))
        .thenReturn(Optional.of(event));
    when(webhookProcessingService.process(any()))
        .thenThrow(new RuntimeException("could not execute statement; SQL [n/a]"));

    mockMvc.perform(post("/api/v1/billing/webhooks/stripe")
            .header("Stripe-Signature", "t=1,v1=sig")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.title").value("Internal Server Error"))
        .andExpect(jsonPath("$.status").value(500));
  }
}
