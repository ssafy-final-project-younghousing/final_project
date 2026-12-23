package com.youthhousing.consultation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.consultation.api.dto.AnalysisView;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalysisResult;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.domain.SourceType;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.youthhousing.common.external.GmsResponsesClient;
import tools.jackson.databind.json.JsonMapper;

class ConsultationFollowupServiceTest {
    private static final SourceChunk SOURCE = new SourceChunk(3L, SourceType.LAW, "주택임대차보호법", "제3조", "2026-01-02", "https://www.law.go.kr", "임대차는 그 등기가 없는 경우에도 임차인이 주택의 인도와 주민등록을 마친 때에는 그 다음 날부터 제삼자에 대하여 효력이 생긴다.");

    @Test
    void 현재_계약과_일치하는_분석만_후속_상담에_사용한다() {
        var result = new AnalysisResult(null, "분석 요약", 50, List.of(), List.of(),
            List.of(new AnalysisResult.Procedure(1, "반환 요청", "확인", List.of("계약서"), List.of())),
            List.of(), List.of(new AnalysisResult.PendingCheck("날짜 확인", "초본")), "");
        var analysis = new AnalysisView(1, 2, 3, "test", null, result, List.of());
        var context = new StringBuilder();
        for (var stale : List.of(new AnalysisInput(7, 1, 3, 100, 50, List.of()),
                new AnalysisInput(7, 2, 4, 100, 50, List.of()), new AnalysisInput(7, 2, 3, 100, 40, List.of()))) {
            ConsultationFollowupService.appendAnalysis(context, stale, analysis);
        }
        assertThat(context.toString()).isEmpty();
        ConsultationFollowupService.appendAnalysis(context, new AnalysisInput(7, 2, 3, 100, 50, List.of()), analysis);
        assertThat(context.toString()).contains("분석 요약", "반환 요청", "계약서", "날짜 확인", "초본");
    }

    @Test
    void 검색된_원문과_일치하는_인용만_반환한다() {
        var draft = new ConsultationFollowupService.Draft("등록한 사실을 확인하세요.", 3L, "임차인이 주택의 인도와 주민등록을 마친 때에는");
        var reply = ConsultationFollowupService.verify(draft, List.of(SOURCE), "gms-test");
        assertThat(reply.citations()).hasSize(1);
        assertThat(reply.citations().getFirst().sourceUrl()).isEqualTo(SOURCE.sourceUrl());
    }

    @Test
    void 없는_원문이나_바꾼_인용은_답변으로_내보내지_않는다() {
        for (var draft : List.of(
                new ConsultationFollowupService.Draft("답변", 99L, "임차인이 주택의 인도와 주민등록을 마친 때에는"),
                new ConsultationFollowupService.Draft("답변", 3L, "원문에 존재하지 않는 만들어 낸 문장입니다"))) {
            assertThatThrownBy(() -> ConsultationFollowupService.verify(draft, List.of(SOURCE), "test"))
                    .extracting("errorCode").isEqualTo(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    @Test
    void 관련근거가_없으면_모델을_호출하지않고_명시적_상태를_저장한다() {
        var consultations = mock(ConsultationService.class);
        var sources = mock(SourceRetriever.class);
        var limiter = mock(AnalysisRateLimiter.class);
        var client = mock(GmsResponsesClient.class);
        var chats = mock(ConsultationChatHistory.class);
        var input = new com.youthhousing.consultation.domain.AnalysisInput(7, 1, 8, 100, 50, List.of());
        when(consultations.followupInput(1, 7)).thenReturn(input);
        when(chats.contextVersion(input)).thenReturn("context");
        when(chats.recent(1, 7, "context")).thenReturn(List.of());
        when(sources.retrieve(input, "우주여행 피자")).thenReturn(List.of());
        when(chats.save(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(input),
            org.mockito.ArgumentMatchers.eq("key"), org.mockito.ArgumentMatchers.eq("우주여행 피자"), org.mockito.ArgumentMatchers.any()))
            .thenAnswer(call -> {
                ConsultationFollowupService.Reply reply = call.getArgument(4);
                assertThat(reply.status()).isEqualTo("NO_RELEVANT_EVIDENCE");
                return new ConsultationChatHistory.Exchange(9, "우주여행 피자", reply.answer(), List.of(), null,
                    reply.status(), java.time.Instant.now());
            });
        var service = new ConsultationFollowupService(consultations, sources, limiter, client, JsonMapper.builder().build(), chats);
        var reply = service.reply(1, 7, "우주여행 피자", List.of(), "key");
        assertThat(reply.status()).isEqualTo("NO_RELEVANT_EVIDENCE");
        assertThat(reply.citations()).isEmpty();
        verifyNoInteractions(client);
    }

    @Test
    @SuppressWarnings("unchecked")
    void 소유권_확인에_실패하면_모델을_호출하지_않는다() {
        ConsultationService consultations = mock(ConsultationService.class);
        SourceRetriever sources = mock(SourceRetriever.class);
        AnalysisRateLimiter limiter = mock(AnalysisRateLimiter.class);
        GmsResponsesClient client = mock(GmsResponsesClient.class);
        when(consultations.followupInput(2L, 1L)).thenThrow(new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        var service = new ConsultationFollowupService(consultations, sources, limiter, client, JsonMapper.builder().build(), mock(ConsultationChatHistory.class));
        assertThatThrownBy(() -> service.reply(2L, 1L, "준비 서류는 무엇인가요?"))
                .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_NOT_FOUND);
        verifyNoInteractions(sources, limiter, client);
    }
}
