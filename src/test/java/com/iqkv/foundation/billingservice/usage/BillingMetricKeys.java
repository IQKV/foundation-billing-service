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

package com.iqkv.foundation.billingservice.usage;

/**
 * Billing-service-local metric key constants used by usage tests.
 *
 * <p>These keys mirror the metric identifiers consumed from the usage SPI without depending on
 * the producer's own metric-key constant surface.
 */
public final class BillingMetricKeys {

  /**
   * Metric key for consumed platform API calls.
   */
  public static final String PLATFORM_API_CALLS = "platform.api.calls";

  /**
   * Metric key for accumulated platform storage usage in bytes.
   */
  public static final String PLATFORM_STORAGE_BYTES = "platform.storage.bytes";

  private BillingMetricKeys() {
  }
}
