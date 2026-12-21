package com.iqkv.foundation.billingservice.plan;

/**
 * A per-plan allowance for a single metered metric key, declared under
 * {@code entitlement.meters.<metricKey>} in the plan catalog.
 *
 * <p>The metric key is registered in the platform metric catalog; only the per-plan
 * allowance is declared here, keeping billing domain-agnostic.
 *
 * @param unit   the metric unit ({@code BYTES}, {@code COUNT}, {@code DURATION_MS},
 *               {@code CURRENCY_MINOR}, {@code RATIO})
 * @param limit  allowance per period; {@code 0} means unlimited
 * @param period the allowance window ({@code MONTH}, {@code DAY}, {@code TOTAL});
 *               {@code null} means the plan's billing period
 */
public record MeterAllowance(
    String unit,
    long limit,
    String period
) {
  public MeterAllowance {
    if (limit < 0) {
      throw new IllegalArgumentException("limit must be >= 0");
    }
  }
}
