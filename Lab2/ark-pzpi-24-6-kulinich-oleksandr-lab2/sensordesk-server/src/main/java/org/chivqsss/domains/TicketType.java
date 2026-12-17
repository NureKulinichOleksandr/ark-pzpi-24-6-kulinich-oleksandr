package org.chivqsss.domains;

/**
 * Тип заявки на обслуговування. Автоматичні типи породжуються правилами відмов.
 */
public enum TicketType {
    OFFLINE,
    OVERHEAT,
    UNDERVOLTAGE,
    MANUAL
}
