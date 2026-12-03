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

import java.time.LocalDateTime;

/**
 * Materialized running total for one {@code (subject, metric, window)} — the O(1) read behind gates
 * and the {@code consumed} display.
 *
 * <p>Updated transactionally alongside the ledger by the ingest service and overwritten by
 * reconciliation for gauge metrics. Phase 1 uses the single cumulative window {@code "ALL"}.
 */
public class UsageCurrent {

  private String subjectType;
  private String subjectKey;
  private String metric;
  private String windowKey;
  private long value;
  private LocalDateTime updatedAt;

  public UsageCurrent() {
  }

  public String getSubjectType() {
    return subjectType;
  }

  public void setSubjectType(String subjectType) {
    this.subjectType = subjectType;
  }

  public String getSubjectKey() {
    return subjectKey;
  }

  public void setSubjectKey(String subjectKey) {
    this.subjectKey = subjectKey;
  }

  public String getMetric() {
    return metric;
  }

  public void setMetric(String metric) {
    this.metric = metric;
  }

  public String getWindowKey() {
    return windowKey;
  }

  public void setWindowKey(String windowKey) {
    this.windowKey = windowKey;
  }

  public long getValue() {
    return value;
  }

  public void setValue(long value) {
    this.value = value;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(LocalDateTime updatedAt) {
    this.updatedAt = updatedAt;
  }
}
