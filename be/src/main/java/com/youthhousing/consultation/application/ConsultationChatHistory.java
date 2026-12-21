package com.youthhousing.consultation.application;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.event.UserWithdrawn;
import com.youthhousing.consultation.api.dto.CitationView;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.persistence.ChatExchangeMapper;
import com.youthhousing.consultation.persistence.ChatExchangeRow;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** 원문 검증을 통과한 대화만 저장한다. 계정·사례·현재 사실 버전별로 분리한다. */
@Service
public class ConsultationChatHistory {
    private static final TypeReference<List<CitationView>> CITATIONS = new TypeReference<>() {};
    // Dependencies
    private final ChatExchangeMapper mapper;
    private final ConsultationService consultations;
    private final JsonMapper json;
    private final Clock clock;

    // Constructor
    public ConsultationChatHistory(ChatExchangeMapper mapper, ConsultationService consultations, JsonMapper json, Clock clock) {
        this.mapper = mapper;
        this.consultations = consultations;
        this.json = json;
        this.clock = clock;
    }

    public record Exchange(
        long exchangeId,
        String question,
        String answer,
        List<CitationView> citations,
        String modelVersion,
        String status,
        Instant createdAt) {}

    public record Page(
        List<Exchange> items,
        boolean hasMore,
        Long nextBeforeId,
        String contextVersion) {}

    // Business methods
    public String contextVersion(AnalysisInput input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(json.writeValueAsString(input).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    @Transactional(readOnly = true)
    public Page page(long userId, long caseId, Long beforeId, int size) {
        String context = contextVersion(consultations.followupInput(userId, caseId));
        var rows = mapper.findPage(userId, caseId, context, beforeId, size + 1);
        boolean more = rows.size() > size;
        var selected = new ArrayList<>(rows.subList(0, Math.min(size, rows.size())));
        Long cursor = more ? selected.getLast().getExchangeId() : null;
        Collections.reverse(selected);
        return new Page(selected.stream().map(this::view).toList(), more, cursor, context);
    }

    public List<Exchange> recent(long userId, long caseId, String context) {
        var rows = new ArrayList<>(mapper.findPage(userId, caseId, context, null, 3));
        Collections.reverse(rows);
        return rows.stream().map(this::view).toList();
    }

    public Exchange cached(long userId, long caseId, String key, String question, String context) {
        var row = mapper.findRequest(userId, caseId, key);
        if (row == null) return null;
        if (!context.equals(row.getContextVersion()) || !question.equals(row.getQuestion())) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        return view(row);
    }

    @Transactional
    public Exchange save(long userId, AnalysisInput input, String key, String question,
        ConsultationFollowupService.Reply reply) {
        String context = contextVersion(input);
        if (!context.equals(contextVersion(consultations.followupInput(userId, input.caseId())))) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }
        var row = new ChatExchangeRow(null, userId, input.caseId(), context, key, question, reply.answer(),
            json.writeValueAsString(reply.citations()), reply.modelVersion(), reply.status(), LocalDateTime.now(clock));
        try {
            mapper.insert(row);
            return view(row);
        } catch (DuplicateKeyException duplicate) {
            var previous = cached(userId, input.caseId(), key, question, context);
            if (previous == null) throw duplicate;
            return previous;
        }
    }

    @EventListener
    @Transactional
    public void onWithdrawal(UserWithdrawn event) {
        mapper.deleteByUser(event.userId());
    }

    // Private helpers
    private Exchange view(ChatExchangeRow row) {
        return new Exchange(row.getExchangeId(), row.getQuestion(), row.getAnswer(),
            json.readValue(row.getCitations(), CITATIONS), row.getModelVersion(), row.getStatus(),
            row.getCreatedAt().toInstant(ZoneOffset.UTC));
    }
}
