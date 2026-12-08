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

package com.iqkv.foundation.billingservice.shared.exception;

/**
 * Thrown when a payment gateway webhook event cannot be verified or processed — e.g. an
 * invalid signature, a deserialization failure or missing required metadata.
 * Mapped to HTTP 400 Bad Request by the global exception handler, which exposes the
 * rejection reason in an RFC 7807 {@code application/problem+json} response body.
 */
public class WebhookProcessingException extends BillingServiceException {

  public WebhookProcessingException(final String message) {
    super(message);
  }

  public WebhookProcessingException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
