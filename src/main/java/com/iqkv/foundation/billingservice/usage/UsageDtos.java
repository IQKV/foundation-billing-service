package com.iqkv.foundation.billingservice.usage;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTOs for the usage-metering API surface.
 */
public final class UsageDtos {

  private UsageDtos() {
  }

  /**
   * One metric's recorded consumption for a subject.
   *
   * @param metric    the registered metric key
   * @param unit      the metric unit, or {@code null} when the metric is no longer in the catalog
   * @param value     the recorded running total
   * @param updatedAt when the total was last updated
   */
  public record UsageEntry(String metric, String unit, long value, LocalDateTime updatedAt) {
  }

  /**
   * All recorded totals for a subject.
   */
  public record SubjectUsageResponse(String subjectType, String subjectKey, List<UsageEntry> metrics) {
  }

  /**
   * A metric's usage over time, bucketed for graphing.
   */
  public record UsageSeriesResponse(
      String subjectType,
      String subjectKey,
      String metric,
      String unit,
      List<UsagePoint> points
  ) {
  }

  /**
   * A page of a subject's consumption report.
   */
  public record PagedUsageReportResponse(
      List<UsageEntry> content,
      int page,
      int size,
      long totalElements,
      int totalPages
  ) {
  }

  /**
   * Query parameters for the consumption report.
   */
  public record UsageReportQuery(Integer page, Integer size, String metric) {
    public UsageReportQuery {
      page = page != null && page >= 0 ? page : 0;
      size = size != null && size > 0 ? Math.min(size, 100) : 20;
    }

    public int offset() {
      return page * size;
    }
  }
}
