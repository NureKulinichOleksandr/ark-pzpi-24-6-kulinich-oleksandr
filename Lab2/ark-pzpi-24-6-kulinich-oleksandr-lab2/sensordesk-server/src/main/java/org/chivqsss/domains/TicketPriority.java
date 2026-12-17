package org.chivqsss.domains;

/**
 * Пріоритет заявки. Залежить від критичності об'єкта та типу відмови.
 */
public enum TicketPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
