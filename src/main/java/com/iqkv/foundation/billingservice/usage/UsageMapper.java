package com.iqkv.foundation.billingservice.usage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Ledger and materialized-total access for the usage-metering module.
 *
 * <p>Writes are idempotent or conflict-safe ({@code ON CONFLICT}) so a redelivered message or a
 * concurrent reconciliation pass never double-counts.
 */
@Mapper
public interface UsageMapper {

  /**
   * Appends a ledger row, ignoring a duplicate {@code event_id}.
   *
   * @return the number of rows inserted ({@code 0} for a duplicate)
   */
  int insertEventIfAbsent(UsageEvent event);

  /**
   * Adds a delta to the subject's running total, creating the row on first use.
   */
  int addDelta(@Param("subjectType") String subjectType,
               @Param("subjectKey") String subjectKey,
               @Param("metric") String metric,
               @Param("value") long value);

  /**
   * Overwrites the subject's running total with an authoritative level.
   */
  int setLevel(@Param("subjectType") String subjectType,
               @Param("subjectKey") String subjectKey,
               @Param("metric") String metric,
               @Param("value") long value);

  Optional<UsageCurrent> findCurrent(@Param("subjectType") String subjectType,
                                     @Param("subjectKey") String subjectKey,
                                     @Param("metric") String metric);

  List<UsageCurrent> findCurrentBySubject(@Param("subjectType") String subjectType,
                                          @Param("subjectKey") String subjectKey);

  List<SubjectRef> findDistinctSubjects();

  List<UsagePoint> findCounterSeries(@Param("subjectType") String subjectType,
                                     @Param("subjectKey") String subjectKey,
                                     @Param("metric") String metric,
                                     @Param("from") Instant from,
                                     @Param("to") Instant to,
                                     @Param("bucket") String bucket);

  List<UsagePoint> findGaugeSeries(@Param("subjectType") String subjectType,
                                   @Param("subjectKey") String subjectKey,
                                   @Param("metric") String metric,
                                   @Param("from") Instant from,
                                   @Param("to") Instant to,
                                   @Param("bucket") String bucket);

  List<UsageCurrent> findCurrentPage(@Param("limit") int limit,
                                     @Param("offset") int offset,
                                     @Param("subjectType") String subjectType,
                                     @Param("subjectKey") String subjectKey,
                                     @Param("metric") String metric);

  long countCurrent(@Param("subjectType") String subjectType,
                    @Param("subjectKey") String subjectKey,
                    @Param("metric") String metric);
}
