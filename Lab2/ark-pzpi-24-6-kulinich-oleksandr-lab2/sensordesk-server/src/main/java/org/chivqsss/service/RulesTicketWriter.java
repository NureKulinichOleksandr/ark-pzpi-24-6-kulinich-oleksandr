package org.chivqsss.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Ticket;
import org.chivqsss.repository.TicketRepository;

/**
 * Окрема транзакція для вставки автоматичної заявки: дозволяє перехопити
 * порушення унікального індексу відкритих заявок без зриву зовнішньої транзакції.
 */
@Component
public class RulesTicketWriter {

    private final TicketRepository ticketRepository;

    public RulesTicketWriter(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Ticket create(Ticket ticket) {
        return ticketRepository.saveAndFlush(ticket);
    }
}
