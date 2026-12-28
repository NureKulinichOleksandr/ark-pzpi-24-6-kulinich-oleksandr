package org.chivqsss.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.DiagnosticProposal;
import org.chivqsss.domains.Instruction;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.ProposalStatus;
import org.chivqsss.domains.Ticket;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.DiagnosticProposalRepository;
import org.chivqsss.repository.InstructionRepository;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.DiagnosticDtos.DiagnosticProposalResponse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * LLM-чернетки плану діагностики за інструкцією поста з посиланнями на фрагменти.
 * Чернетка зберігається як PROPOSED; рішення про використання ухвалює людина.
 */
@Service
public class DiagnosticService {

    private static final String SYSTEM_PROMPT =
            "Ти помічник сервісного інженера. Сформуй стислий покроковий план діагностики поста "
                    + "за наведеною інструкцією та вкажи посилання на фрагменти інструкції [1]..[N].";

    private final TicketRepository ticketRepository;
    private final PostRepository postRepository;
    private final InstructionRepository instructionRepository;
    private final DiagnosticProposalRepository proposalRepository;
    private final LlmClient llmClient;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public DiagnosticService(TicketRepository ticketRepository, PostRepository postRepository,
                             InstructionRepository instructionRepository,
                             DiagnosticProposalRepository proposalRepository, LlmClient llmClient,
                             SecurityUtils securityUtils, AuditService auditService, ObjectMapper objectMapper) {
        this.ticketRepository = ticketRepository;
        this.postRepository = postRepository;
        this.instructionRepository = instructionRepository;
        this.proposalRepository = proposalRepository;
        this.llmClient = llmClient;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public DiagnosticProposalResponse draft(UUID ticketId) {
        UUID tenantId = securityUtils.currentTenantId();
        Ticket ticket = ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "ticket.notFound"));
        Post post = postRepository.findByIdAndTenantId(ticket.getPostId(), tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        Instruction instruction = instructionRepository.findByPostId(post.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "instruction.notFound"));

        List<String> fragments = splitFragments(instruction.getContent());
        String prompt = "Пост " + post.getSerialNumber() + " (" + post.getName() + "). Заявка: " + ticket.getTitle()
                + ". Інструкція:\n" + instruction.getContent()
                + "\nПоверни план діагностики покроково з посиланнями на фрагменти інструкції.";
        String content = llmClient.complete(SYSTEM_PROMPT, prompt)
                .orElseGet(() -> fallbackDraft(post, fragments));

        DiagnosticProposal proposal = new DiagnosticProposal();
        proposal.setId(UUID.randomUUID());
        proposal.setTenantId(tenantId);
        proposal.setTicketId(ticket.getId());
        proposal.setPostId(post.getId());
        proposal.setInstructionVersion(instruction.getVersion());
        proposal.setContent(content);
        proposal.setReferencesJson(writeReferences(fragments));
        proposal.setStatus(ProposalStatus.PROPOSED);
        proposal.setCreatedBy(securityUtils.requireUser().userId());
        proposal.setCreatedAt(Instant.now());
        DiagnosticProposal saved = proposalRepository.save(proposal);
        auditService.log("DRAFT", "DIAGNOSTIC_PROPOSAL", saved.getId(), null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DiagnosticProposalResponse> list(UUID ticketId) {
        UUID tenantId = securityUtils.currentTenantId();
        ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "ticket.notFound"));
        return proposalRepository.findAllByTenantIdAndTicketIdOrderByCreatedAtDesc(tenantId, ticketId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DiagnosticProposalResponse get(UUID id) {
        UUID tenantId = securityUtils.currentTenantId();
        DiagnosticProposal proposal = proposalRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "diagnostic.notFound"));
        return toResponse(proposal);
    }

    @Transactional
    public DiagnosticProposalResponse approve(UUID id) {
        return decide(id, ProposalStatus.APPROVED, "APPROVE");
    }

    @Transactional
    public DiagnosticProposalResponse reject(UUID id) {
        return decide(id, ProposalStatus.REJECTED, "REJECT");
    }

    private DiagnosticProposalResponse decide(UUID id, ProposalStatus target, String auditAction) {
        UUID tenantId = securityUtils.currentTenantId();
        DiagnosticProposal proposal = proposalRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "diagnostic.notFound"));
        if (proposal.getStatus() != ProposalStatus.PROPOSED) {
            throw new ApiException(ErrorCode.CONFLICT, "diagnostic.alreadyDecided");
        }
        proposal.setStatus(target);
        proposal.setDecidedBy(securityUtils.requireUser().userId());
        proposal.setDecidedAt(Instant.now());
        DiagnosticProposal saved = proposalRepository.save(proposal);
        auditService.log(auditAction, "DIAGNOSTIC_PROPOSAL", saved.getId(), null);
        return toResponse(saved);
    }

    private static List<String> splitFragments(String text) {
        List<String> fragments = new ArrayList<>();
        if (text == null) {
            return fragments;
        }
        for (String part : text.split("(?<=[.!?])\\s+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                fragments.add(trimmed);
            }
        }
        return fragments;
    }

    private static String fallbackDraft(Post post, List<String> fragments) {
        StringBuilder draft = new StringBuilder("Чернетка плану діагностики поста ")
                .append(post.getSerialNumber()).append(":\n");
        for (int i = 0; i < fragments.size(); i++) {
            draft.append(i + 1).append(". ").append(fragments.get(i))
                    .append(" [фрагмент ").append(i + 1).append("]\n");
        }
        return draft.toString().trim();
    }

    private String writeReferences(List<String> fragments) {
        try {
            return objectMapper.writeValueAsString(fragments);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private List<String> readReferences(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private DiagnosticProposalResponse toResponse(DiagnosticProposal proposal) {
        return new DiagnosticProposalResponse(proposal.getId(), proposal.getTicketId(), proposal.getPostId(),
                proposal.getInstructionVersion(), proposal.getContent(), readReferences(proposal.getReferencesJson()),
                proposal.getStatus(), proposal.getCreatedBy(), proposal.getDecidedBy(),
                proposal.getCreatedAt(), proposal.getDecidedAt());
    }
}
