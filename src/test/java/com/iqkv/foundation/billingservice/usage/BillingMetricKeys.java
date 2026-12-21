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
