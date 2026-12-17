package org.chivqsss.domains;

/**
 * Стани життєвого циклу заявки:
 * Нова > Призначена > Запланована > У роботі > Очікує перевірки > Виконана.
 * Невдала перевірка повертає заявку «У роботі».
 */
public enum TicketStatus {
    NEW,
    ASSIGNED,
    SCHEDULED,
    IN_PROGRESS,
    AWAITING_VERIFICATION,
    DONE,
    CANCELLED
}
