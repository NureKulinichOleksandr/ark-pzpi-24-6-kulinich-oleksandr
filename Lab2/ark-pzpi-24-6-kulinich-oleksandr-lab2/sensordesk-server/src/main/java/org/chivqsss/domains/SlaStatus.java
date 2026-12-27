package org.chivqsss.domains;

/**
 * Стан дотримання цільового часу реакції (SLA) на заявку.
 */
public enum SlaStatus {
    PENDING,
    MET,
    BREACHED
}
