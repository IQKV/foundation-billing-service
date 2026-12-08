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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.iqkv.foundation.billingservice.infrastructure.persistence.UsageMapper;
import com.iqkv.foundation.billingservice.subscription.SubjectType;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubject;
import com.iqkv.foundation.usage.spi.MetricUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsageQueryService Unit Tests")
class UsageQueryServiceTest {

  @Mock
  private UsageMapper usageMapper;

  @Mock
  private UsageMetricCatalog catalog;

  private UsageQueryService queryService;

  private final SubscriptionSubject subject = new SubscriptionSubject(SubjectType.TENANT, "tenant-abc");

  @BeforeEach
  void setUp() {
    queryService = new UsageQueryService(usageMapper, catalog);
  }

  @Test
  @DisplayName("Should return the running totals keyed by metric")
  void shouldReturnConsumedByMetric() {
    // Arrange
    when(usageMapper.findCurrentBySubject(SubjectType.TENANT.name(), "tenant-abc"))
        .thenReturn(List.of(current(BillingMetricKeys.PLATFORM_API_CALLS, 3L), current(BillingMetricKeys.PLATFORM_STORAGE_BYTES, 1024L)));

    // Act
    final Map<String, Long> consumed = queryService.consumedByMetric(subject);

    // Assert
    assertThat(consumed)
        .containsEntry(BillingMetricKeys.PLATFORM_API_CALLS, 3L)
        .containsEntry(BillingMetricKeys.PLATFORM_STORAGE_BYTES, 1024L);
  }

  @Test
  @DisplayName("Should reject an unknown metric")
  void shouldRejectUnknownMetric() {
    // Arrange
    when(catalog.resolve("unknown.metric")).thenReturn(Optional.empty());

    // Act / Assert
    assertThatThrownBy(() -> queryService.series(subject, "unknown.metric", null, null, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Unknown metric");
  }

  @Test
  @DisplayName("Should reject an invalid bucket")
  void shouldRejectInvalidBucket() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric(MetricKind.GAUGE)));

    // Act / Assert
    assertThatThrownBy(() -> queryService.series(subject, BillingMetricKeys.PLATFORM_API_CALLS, null, null, "century"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Invalid bucket");
  }

  @Test
  @DisplayName("Should sum counters over buckets")
  void shouldUseCounterSeriesForCounterMetric() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric(MetricKind.COUNTER)));
    when(usageMapper.findCounterSeries(eq(SubjectType.TENANT.name()), eq("tenant-abc"),
        eq(BillingMetricKeys.PLATFORM_API_CALLS), any(), any(), eq("day")))
        .thenReturn(List.of(new UsagePoint(LocalDateTime.now(), 10L)));

    // Act
    final UsageDtos.UsageSeriesResponse response =
        queryService.series(subject, BillingMetricKeys.PLATFORM_API_CALLS, null, null, null);

    // Assert
    assertThat(response.points()).hasSize(1);
    assertThat(response.unit()).isEqualTo(MetricUnit.COUNT.name());
    verify(usageMapper, never()).findGaugeSeries(any(), any(), any(), any(), any(), any());
  }

  @Test
  @DisplayName("Should take the peak level of gauges over buckets")
  void shouldUseGaugeSeriesForGaugeMetric() {
    // Arrange
    final UsageMetric storageMetric = metric(MetricKind.GAUGE);
    storageMetric.setMetric(BillingMetricKeys.PLATFORM_STORAGE_BYTES);
    when(catalog.resolve(BillingMetricKeys.PLATFORM_STORAGE_BYTES)).thenReturn(Optional.of(storageMetric));
    when(usageMapper.findGaugeSeries(eq(SubjectType.TENANT.name()), eq("tenant-abc"),
        eq(BillingMetricKeys.PLATFORM_STORAGE_BYTES), any(), any(), eq("hour")))
        .thenReturn(List.of(new UsagePoint(LocalDateTime.now(), 2048L)));

    // Act
    final UsageDtos.UsageSeriesResponse response =
        queryService.series(subject, BillingMetricKeys.PLATFORM_STORAGE_BYTES, null, null, "hour");

    // Assert
    assertThat(response.points()).hasSize(1);
    verify(usageMapper, never()).findCounterSeries(any(), any(), any(), any(), any(), any());
  }

  @Test
  @DisplayName("Should page the subject's consumption report")
  void shouldPageConsumptionReport() {
    // Arrange
    when(usageMapper.findCurrentPage(anyInt(), anyInt(), eq(SubjectType.TENANT.name()), eq("tenant-abc"), eq(null)))
        .thenReturn(List.of(current(BillingMetricKeys.PLATFORM_API_CALLS, 5L)));
    when(usageMapper.countCurrent(SubjectType.TENANT.name(), "tenant-abc", null)).thenReturn(1L);

    // Act
    final UsageDtos.PagedUsageReportResponse report =
        queryService.report(subject, new UsageDtos.UsageReportQuery(null, null, null));

    // Assert
    assertThat(report.content()).hasSize(1);
    assertThat(report.totalElements()).isEqualTo(1L);
    assertThat(report.totalPages()).isEqualTo(1);
    assertThat(report.page()).isZero();
    assertThat(report.size()).isEqualTo(20);
  }

  private UsageCurrent current(final String metric, final long value) {
    final UsageCurrent current = new UsageCurrent();
    current.setMetric(metric);
    current.setValue(value);
    current.setUpdatedAt(LocalDateTime.now());
    return current;
  }

  private UsageMetric metric(final MetricKind kind) {
    final UsageMetric metric = new UsageMetric();
    metric.setMetric(BillingMetricKeys.PLATFORM_API_CALLS);
    metric.setUnit(MetricUnit.COUNT);
    metric.setKind(kind);
    metric.setProvider("platform");
    metric.setActive(true);
    return metric;
  }
}
