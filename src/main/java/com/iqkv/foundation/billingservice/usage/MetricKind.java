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

/**
 * Capture semantics of a registered metric — how its value reaches the store.
 *
 * <ul>
 *   <li>{@code COUNTER} — reported as deltas and summed over a window (e.g. API calls).</li>
 *   <li>{@code GAUGE} — a point-in-time level owned by the source of truth and reconciled on a
 *   schedule (e.g. bytes stored, objects); deltas may still arrive but the level is authoritative.</li>
 * </ul>
 */
public enum MetricKind {
  COUNTER,
  GAUGE
}
