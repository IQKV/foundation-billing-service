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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.iqkv.foundation.billingservice.infrastructure.persistence.UsageMapper;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubject;
import org.springframework.stereotype.Service;

/**
 * Read-side queries over the usage ledger and materialized totals.
 */
@Service
public class UsageQueryService {

  private static final Set<String> BUCKETS = Set.of("hour", "day", "week", "month");
  private static final String DEFAULT_BUCKET = "day";
  private static final long DEFAULT_RANGE_DAYS = 30L;

  private final UsageMapper usageMapper;
  private final UsageMetricCatalog catalog;

  public UsageQueryService(final UsageMapper usageMapper, final UsageMetricCatalog catalog) {
    this.usageMapper = usageMapper;
    this.catalog = catalog;
  }

  /**
   * Returns the subject's recorded running totals keyed by metric, for enrichment of entitlement
   * responses.
   */
  public Map<String, Long> consumedByMetric(final SubscriptionSubject subject) {
    return usageMapper.findCurrentBySubject(subject.type().name(), subject.key()).stream()
        .collect(Collectors.toMap(UsageCurrent::getMetric, UsageCurrent::getValue, (first, second) -> second));
  }

  /**
   * Returns all recorded totals for the subject.
   */
  public UsageDtos.SubjectUsageResponse currentForSubject(final SubscriptionSubject subject) {
    final List<UsageDtos.UsageEntry> entries = usageMapper
        .findCurrentBySubject(subject.type().name(), subject.key()).stream()
        .map(this::toEntry)
        .toList();
    return new UsageDtos.SubjectUsageResponse(subject.type().name(), subject.key(), entries);
  }

  /**
   * Returns a metric's usage over time, bucketed for graphing.
   *
   * <p>Counters are summed per bucket; gauges take the peak level observed in the bucket.
   *
   * @param bucket one of {@code hour}, {@code day}, {@code week}, {@code month}; defaults to
   *     {@code day}
   * @throws IllegalArgumentException when the metric is not registered or the bucket is invalid
   */
  public UsageDtos.UsageSeriesResponse series(final SubscriptionSubject subject, final String metric,
                                              final Instant from, final Instant to, final String bucket) {
    final UsageMetric definition = catalog.resolve(metric)
        .orElseThrow(() -> new IllegalArgumentException("Unknown metric: " + metric));
    final String normalizedBucket = normalizeBucket(bucket);
    final Instant end = to != null ? to : Instant.now();
    final Instant start = from != null ? from : end.minus(DEFAULT_RANGE_DAYS, ChronoUnit.DAYS);

    final List<UsagePoint> points = definition.getKind() == MetricKind.COUNTER
        ? usageMapper.findCounterSeries(subject.type().name(), subject.key(), metric, start, end, normalizedBucket)
        : usageMapper.findGaugeSeries(subject.type().name(), subject.key(), metric, start, end, normalizedBucket);

    return new UsageDtos.UsageSeriesResponse(
        subject.type().name(), subject.key(), metric, definition.getUnit().name(), points);
  }

  /**
   * Returns a page of the subject's consumption report, optionally filtered to one metric.
   */
  public UsageDtos.PagedUsageReportResponse report(final SubscriptionSubject subject,
                                                   final UsageDtos.UsageReportQuery query) {
    final String subjectType = subject.type().name();
    final String subjectKey = subject.key();
    final List<UsageDtos.UsageEntry> content = usageMapper
        .findCurrentPage(query.size(), query.offset(), subjectType, subjectKey, query.metric()).stream()
        .map(this::toEntry)
        .toList();
    final long total = usageMapper.countCurrent(subjectType, subjectKey, query.metric());
    final int totalPages = query.size() > 0 ? (int) Math.ceil((double) total / query.size()) : 0;
    return new UsageDtos.PagedUsageReportResponse(content, query.page(), query.size(), total, totalPages);
  }

  private UsageDtos.UsageEntry toEntry(final UsageCurrent current) {
    final String unit = catalog.resolve(current.getMetric())
        .map(metric -> metric.getUnit().name())
        .orElse(null);
    return new UsageDtos.UsageEntry(current.getMetric(), unit, current.getValue(), current.getUpdatedAt());
  }

  private String normalizeBucket(final String bucket) {
    if (bucket == null || bucket.isBlank()) {
      return DEFAULT_BUCKET;
    }
    final String normalized = bucket.toLowerCase();
    if (!BUCKETS.contains(normalized)) {
      throw new IllegalArgumentException("Invalid bucket: " + bucket);
    }
    return normalized;
  }
}
