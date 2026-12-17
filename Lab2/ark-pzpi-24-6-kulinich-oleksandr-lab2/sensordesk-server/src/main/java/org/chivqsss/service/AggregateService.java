package org.chivqsss.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.DailyAggregateRepository;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AggregateDtos.AggregateResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Сервіс перегляду добових агрегатів телеметрії поста.
 */
@Service
public class AggregateService {

    private final DailyAggregateRepository aggregateRepository;
    private final PostRepository postRepository;
    private final SecurityUtils securityUtils;

    public AggregateService(DailyAggregateRepository aggregateRepository, PostRepository postRepository,
                            SecurityUtils securityUtils) {
        this.aggregateRepository = aggregateRepository;
        this.postRepository = postRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional(readOnly = true)
    public List<AggregateResponse> list(UUID postId, LocalDate from, LocalDate to) {
        UUID tenantId = securityUtils.currentTenantId();
        postRepository.findByIdAndTenantId(postId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        LocalDate effectiveTo = (to == null) ? LocalDate.now() : to;
        LocalDate effectiveFrom = (from == null) ? effectiveTo.minusDays(30) : from;
        return aggregateRepository
                .findAllByTenantIdAndPostIdAndAggregateDateBetweenOrderByAggregateDateAsc(
                        tenantId, postId, effectiveFrom, effectiveTo)
                .stream().map(AggregateResponse::from).toList();
    }
}
