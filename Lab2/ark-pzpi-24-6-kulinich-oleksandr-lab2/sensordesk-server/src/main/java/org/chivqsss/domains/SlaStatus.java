package org.chivqsss.domains;

import java.time.Instant;

/**
 * Стан дотримання цільового часу реакції (SLA) на заявку.
 */
public enum SlaStatus {
    PENDING,
    MET,
    BREACHED;

    public static SlaStatus evaluate(Instant dueAt, Instant firstResponseAt, Instant now) {
        if (firstResponseAt != null) {
            return dueAt == null || !firstResponseAt.isAfter(dueAt) ? MET : BREACHED;
        }
        return dueAt != null && now.isAfter(dueAt) ? BREACHED : PENDING;
    }
}
