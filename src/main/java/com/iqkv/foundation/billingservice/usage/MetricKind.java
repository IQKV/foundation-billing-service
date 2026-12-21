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
