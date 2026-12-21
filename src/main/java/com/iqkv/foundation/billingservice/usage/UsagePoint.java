package com.iqkv.foundation.billingservice.usage;

import java.time.LocalDateTime;

/**
 * One time-series point: a bucket start and the aggregated value recorded within it.
 *
 * <p>Counters are summed per bucket (usage per interval); gauges take the maximum observed level
 * in the bucket (the level during that interval).
 *
 * @param bucket the start of the bucket
 * @param value  the aggregated value
 */
public record UsagePoint(LocalDateTime bucket, long value) {
}
