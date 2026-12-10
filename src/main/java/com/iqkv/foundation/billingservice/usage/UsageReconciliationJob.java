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

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.iqkv.foundation.billingservice.infrastructure.persistence.UsageMapper;
import com.iqkv.foundation.usage.spi.SubjectType;
import com.iqkv.foundation.usage.spi.UsageEventKind;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import com.iqkv.foundation.usage.spi.UsageSnapshot;
import com.iqkv.foundation.usage.spi.UsageSnapshotRequest;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Periodically reconciles gauge metrics against their source of truth.
 *
 * <p>For every subject that has recorded consumption, groups its gauge metrics by owning provider and
 * pulls the authoritative level from that provider through {@link UsageSnapshotClient}. Each returned
 * level is folded in as a {@link UsageEventKind#SNAPSHOT} event, correcting any drift from missed or
 * mis-applied deltas. Uses ShedLock so only one instance runs per tick.
 */
@Service
public class UsageReconciliationJob {

  private static final Logger log = LoggerFactory.getLogger(UsageReconciliationJob.class);
  private static final String SOURCE = "reconciliation";

  private final UsageMapper usageMapper;
  private final UsageMetricCatalog catalog;
  private final UsageSnapshotClient snapshotClient;
  private final UsageIngestService ingestService;

  public UsageReconciliationJob(final UsageMapper usageMapper,
                                final UsageMetricCatalog catalog,
                                final UsageSnapshotClient snapshotClient,
                                final UsageIngestService ingestService) {
    this.usageMapper = usageMapper;
    this.catalog = catalog;
    this.snapshotClient = snapshotClient;
    this.ingestService = ingestService;
  }

  /**
   * Reconciles all gauge metrics for all known subjects. Runs every 10 minutes.
   */
  @Scheduled(cron = "0 */10 * * * *")
  @SchedulerLock(name = "usageReconciliation", lockAtMostFor = "PT5M", lockAtLeastFor = "PT1M")
  public void reconcile() {
    final Map<String, List<String>> gaugeMetricsByProvider = gaugeMetricsByProvider();
    if (gaugeMetricsByProvider.isEmpty()) {
      log.debug("No reconciliable gauge metrics registered, skipping reconciliation");
      return;
    }

    final List<SubjectRef> subjects = usageMapper.findDistinctSubjects();
    final int gaugeMetricCount =
        gaugeMetricsByProvider.values().stream().mapToInt(List::size).sum();
    log.info("Usage reconciliation started: {} provider(s), {} gauge metric(s), {} subject(s)",
        gaugeMetricsByProvider.size(), gaugeMetricCount, subjects.size());

    int reconciled = 0;
    for (final SubjectRef subject : subjects) {
      reconciled += reconcileSubject(subject, gaugeMetricsByProvider);
    }
    log.info("Usage reconciliation completed: applied {} snapshot level(s) across {} subject(s)",
        reconciled, subjects.size());
  }

  private Map<String, List<String>> gaugeMetricsByProvider() {
    return catalog.all().stream()
        .filter(metric -> metric.getKind() == MetricKind.GAUGE)
        .filter(metric -> metric.getProvider() != null && !metric.getProvider().isBlank())
        .collect(Collectors.groupingBy(
            UsageMetric::getProvider,
            Collectors.mapping(UsageMetric::getMetric, Collectors.toList())));
  }

  private int reconcileSubject(final SubjectRef subject, final Map<String, List<String>> byProvider) {
    final SubjectType subjectType = SubjectType.valueOf(subject.subjectType());
    int applied = 0;
    for (final Map.Entry<String, List<String>> entry : byProvider.entrySet()) {
      final UsageSnapshotRequest request =
          new UsageSnapshotRequest(subjectType, subject.subjectKey(), entry.getValue());
      log.debug("Reconciling subject={}/{} against provider='{}' metrics={}",
          subject.subjectType(), subject.subjectKey(), entry.getKey(), entry.getValue());
      final var response = snapshotClient.fetch(entry.getKey(), request);
      if (response.isEmpty()) {
        log.debug("Provider '{}' returned no snapshots for subject={}/{}",
            entry.getKey(), subject.subjectType(), subject.subjectKey());
        continue;
      }
      for (final UsageSnapshot snapshot : response.get().snapshots()) {
        if (applySnapshot(subject, snapshot)) {
          applied++;
        }
      }
    }
    return applied;
  }

  private boolean applySnapshot(final SubjectRef subject, final UsageSnapshot snapshot) {
    final UsageReportedEvent event = new UsageReportedEvent(
        snapshotEventId(subject, snapshot),
        SubjectType.valueOf(subject.subjectType()),
        subject.subjectKey(),
        snapshot.metric(),
        UsageEventKind.SNAPSHOT,
        snapshot.value(),
        snapshot.unit(),
        snapshot.observedAt(),
        SOURCE,
        Map.of());
    try {
      final boolean applied = ingestService.ingest(event);
      if (applied) {
        log.debug("Applied snapshot subject={}/{} metric={} value={} unit={}",
            subject.subjectType(), subject.subjectKey(), snapshot.metric(), snapshot.value(),
            snapshot.unit());
      }
      return applied;
    } catch (final RuntimeException e) {
      log.warn("Failed to apply snapshot for subject={}/{} metric={}: {}",
          subject.subjectType(), subject.subjectKey(), snapshot.metric(), e.getMessage());
      return false;
    }
  }

  private String snapshotEventId(final SubjectRef subject, final UsageSnapshot snapshot) {
    return "reconcile:" + subject.subjectType() + ":" + subject.subjectKey() + ":"
        + snapshot.metric() + ":" + snapshot.observedAt();
  }
}
