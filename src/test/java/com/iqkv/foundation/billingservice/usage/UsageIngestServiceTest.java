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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import com.iqkv.foundation.billingservice.infrastructure.persistence.UsageMapper;
import com.iqkv.foundation.usage.spi.MetricUnit;
import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageEventKind;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsageIngestService Unit Tests")
class UsageIngestServiceTest {

  @Mock
  private UsageMetricCatalog catalog;

  @Mock
  private UsageMapper usageMapper;

  private UsageIngestService ingestService;

  @BeforeEach
  void setUp() {
    ingestService = new UsageIngestService(catalog, usageMapper, JsonMapper.builder().build());
  }

  @Test
  @DisplayName("Should drop event for unregistered metric")
  void shouldDropEventForUnregisteredMetric() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.empty());
    final UsageReportedEvent event = event(UsageEventKind.DELTA, 5L, Map.of());

    // Act
    final boolean result = ingestService.ingest(event);

    // Assert
    assertThat(result).isFalse();
    verify(usageMapper, never()).insertEventIfAbsent(any());
  }

  @Test
  @DisplayName("Should ignore a duplicate event without touching the total")
  void shouldIgnoreDuplicateEvent() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric()));
    when(usageMapper.insertEventIfAbsent(any())).thenReturn(0);

    // Act
    final boolean result = ingestService.ingest(event(UsageEventKind.DELTA, 5L, Map.of()));

    // Assert
    assertThat(result).isFalse();
    verify(usageMapper, never()).addDelta(any(), any(), any(), anyLong());
    verify(usageMapper, never()).setLevel(any(), any(), any(), anyLong());
  }

  @Test
  @DisplayName("Should add a delta to the running total for a new DELTA event")
  void shouldAddDeltaForNewDeltaEvent() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric()));
    when(usageMapper.insertEventIfAbsent(any())).thenReturn(1);

    // Act
    final boolean result = ingestService.ingest(event(UsageEventKind.DELTA, 42L, Map.of()));

    // Assert
    assertThat(result).isTrue();
    verify(usageMapper).addDelta(SubjectType.TENANT.name(), "tenant-abc", BillingMetricKeys.PLATFORM_API_CALLS, 42L);
    verify(usageMapper, never()).setLevel(any(), any(), any(), anyLong());
  }

  @Test
  @DisplayName("Should set the level for a new SNAPSHOT event")
  void shouldSetLevelForNewSnapshotEvent() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric()));
    when(usageMapper.insertEventIfAbsent(any())).thenReturn(1);

    // Act
    final boolean result = ingestService.ingest(event(UsageEventKind.SNAPSHOT, 900L, Map.of()));

    // Assert
    assertThat(result).isTrue();
    verify(usageMapper).setLevel(SubjectType.TENANT.name(), "tenant-abc", BillingMetricKeys.PLATFORM_API_CALLS, 900L);
    verify(usageMapper, never()).addDelta(any(), any(), any(), anyLong());
  }

  @Test
  @DisplayName("Should persist the mapped event and serialized metadata")
  void shouldPersistMappedEventWithSerializedMetadata() {
    // Arrange
    when(catalog.resolve(BillingMetricKeys.PLATFORM_API_CALLS)).thenReturn(Optional.of(metric()));
    when(usageMapper.insertEventIfAbsent(any())).thenReturn(1);
    final Instant occurredAt = Instant.now();

    // Act
    ingestService.ingest(new UsageReportedEvent(
        "evt-1", SubjectType.TENANT, "tenant-abc", BillingMetricKeys.PLATFORM_API_CALLS,
        UsageEventKind.DELTA, 7L, MetricUnit.COUNT, occurredAt, "platform-service",
        Map.of("correlationId", "abc")));

    // Assert
    final ArgumentCaptor<UsageEvent> captor = ArgumentCaptor.forClass(UsageEvent.class);
    verify(usageMapper).insertEventIfAbsent(captor.capture());
    final UsageEvent row = captor.getValue();
    assertThat(row.getEventId()).isEqualTo("evt-1");
    assertThat(row.getSubjectType()).isEqualTo("TENANT");
    assertThat(row.getSubjectKey()).isEqualTo("tenant-abc");
    assertThat(row.getMetric()).isEqualTo(BillingMetricKeys.PLATFORM_API_CALLS);
    assertThat(row.getKind()).isEqualTo("DELTA");
    assertThat(row.getValue()).isEqualTo(7L);
    assertThat(row.getUnit()).isEqualTo("COUNT");
    assertThat(row.getOccurredAt()).isEqualTo(occurredAt);
    assertThat(row.getSource()).isEqualTo("platform-service");
    assertThat(row.getMetadata()).contains("correlationId").contains("abc");
  }

  private UsageReportedEvent event(final UsageEventKind kind, final long value, final Map<String, String> metadata) {
    return new UsageReportedEvent(
        "evt-" + value, SubjectType.TENANT, "tenant-abc", BillingMetricKeys.PLATFORM_API_CALLS,
        kind, value, MetricUnit.COUNT, Instant.now(), "platform-service", metadata);
  }

  private UsageMetric metric() {
    final UsageMetric metric = new UsageMetric();
    metric.setMetric(BillingMetricKeys.PLATFORM_API_CALLS);
    metric.setUnit(MetricUnit.COUNT);
    metric.setKind(MetricKind.GAUGE);
    metric.setProvider("platform");
    metric.setActive(true);
    return metric;
  }
}
