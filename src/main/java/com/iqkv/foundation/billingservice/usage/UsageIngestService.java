package com.iqkv.foundation.billingservice.usage;

import com.iqkv.foundation.usage.spi.UsageEventKind;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Folds a reported usage statement into the ledger and the running total.
 *
 * <p>The ledger insert is idempotent on {@code eventId}; when the event was already recorded the
 * total is left untouched, so redelivered messages are applied at most once. Both the ledger row and
 * the {@code usage_current} update happen in one transaction, keeping the materialized total in step
 * with the append-only source of truth.
 *
 * <p>Metrics not present in the catalog are dropped: an unregistered metric has no unit, kind or
 * aggregation, so it cannot be interpreted.
 */
@Service
public class UsageIngestService {

  private static final Logger log = LoggerFactory.getLogger(UsageIngestService.class);

  private final UsageMetricCatalog catalog;
  private final UsageMapper usageMapper;
  private final JsonMapper jsonMapper;

  public UsageIngestService(final UsageMetricCatalog catalog,
                            final UsageMapper usageMapper,
                            final JsonMapper jsonMapper) {
    this.catalog = catalog;
    this.usageMapper = usageMapper;
    this.jsonMapper = jsonMapper;
  }

  /**
   * Ingests one reported usage statement.
   *
   * @param event the neutral usage statement
   * @return {@code true} when the event was new and applied, {@code false} for a duplicate or an
   *     unregistered metric
   */
  @Transactional
  public boolean ingest(final UsageReportedEvent event) {
    if (catalog.resolve(event.metric()).isEmpty()) {
      log.warn("Dropping usage event for unregistered metric={} subject={}/{}",
          event.metric(), event.subjectType(), event.subjectKey());
      return false;
    }

    if (usageMapper.insertEventIfAbsent(toRow(event)) == 0) {
      log.debug("Duplicate usage event ignored: eventId={}", event.eventId());
      return false;
    }

    if (event.kind() == UsageEventKind.DELTA) {
      usageMapper.addDelta(event.subjectType().name(), event.subjectKey(), event.metric(), event.value());
    } else {
      usageMapper.setLevel(event.subjectType().name(), event.subjectKey(), event.metric(), event.value());
    }
    return true;
  }

  private UsageEvent toRow(final UsageReportedEvent event) {
    final UsageEvent row = new UsageEvent();
    row.setEventId(event.eventId());
    row.setSubjectType(event.subjectType().name());
    row.setSubjectKey(event.subjectKey());
    row.setMetric(event.metric());
    row.setKind(event.kind().name());
    row.setValue(event.value());
    row.setUnit(event.unit().name());
    row.setOccurredAt(event.occurredAt());
    row.setSource(event.source());
    row.setMetadata(serializeMetadata(event));
    return row;
  }

  private String serializeMetadata(final UsageReportedEvent event) {
    try {
      return jsonMapper.writeValueAsString(event.metadata());
    } catch (final Exception e) {
      log.warn("Failed to serialize metadata for eventId={}, storing empty object", event.eventId(), e);
      return "{}";
    }
  }
}
