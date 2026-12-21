package com.iqkv.foundation.billingservice.usage;

/**
 * A distinct subject that has recorded consumption, used by reconciliation to enumerate what to
 * re-sync against its source of truth.
 *
 * @param subjectType the subject scope ({@code TENANT} or {@code USER})
 * @param subjectKey  the subject identifier within that scope
 */
public record SubjectRef(String subjectType, String subjectKey) {
}
