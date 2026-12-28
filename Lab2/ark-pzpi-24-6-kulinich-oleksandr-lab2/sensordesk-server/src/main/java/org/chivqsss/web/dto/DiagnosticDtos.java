package org.chivqsss.web.dto;

import org.chivqsss.domains.ProposalStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO LLM-чернеток плану діагностики.
 */
public final class DiagnosticDtos {

    private DiagnosticDtos() {
    }

    public record DiagnosticProposalResponse(
            UUID id,
            UUID ticketId,
            UUID postId,
            Integer instructionVersion,
            String content,
            List<String> references,
            ProposalStatus status,
            UUID createdBy,
            UUID decidedBy,
            Instant createdAt,
            Instant decidedAt) {
    }
}
