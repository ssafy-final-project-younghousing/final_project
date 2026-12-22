package com.youthhousing.consultation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.AnalyzerOutput.CitationDraft;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FailureCode;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.domain.SourceType;
import com.youthhousing.consultation.domain.UserFacts;
import com.youthhousing.consultation.persistence.AiAnalysisRow;
import com.youthhousing.consultation.persistence.ConsultationCaseRow;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.lease.application.LeaseFactsForConsultation;
import com.youthhousing.lease.application.LeaseService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

class ConsultationAnalysisRunnerTest {

    static final long CASE = 21L;
    static final Instant NOW = Instant.parse("2026-12-17T03:00:10Z");
    static final LocalDateTime STARTED = LocalDateTime.of(2026, 12, 17, 3, 0, 0);
    static final AnalysisRequested REQUEST = new AnalysisRequested(CASE, STARTED);
    static final SourceChunk ARTICLE = new SourceChunk(101L, SourceType.LAW, "주택임대차보호법 제4조(임대차기간 등)", "제4조 제2항",
            "2026-01-02", "https://www.law.go.kr/", "임대차기간이 끝난 경우에도 임차인이 보증금을 반환받을 때까지는 임대차관계가 존속되는 것으로 본다.");

    ConsultationMapper mapper;
    LeaseService leaseService;
    SourceRetriever retriever;
    ConsultationAnalyzer analyzer;
    ConsultationJson json;
    ConsultationAnalysisRunner runner;

    @BeforeEach
    void setUp() {
        mapper = mock(ConsultationMapper.class);
        leaseService = mock(LeaseService.class);
        retriever = mock(SourceRetriever.class);
        analyzer = mock(ConsultationAnalyzer.class);
        json = new ConsultationJson(JsonMapper.builder().build());
        runner = new ConsultationAnalysisRunner(mapper, leaseService, retriever, analyzer, json,
                new TransactionTemplate(mock(PlatformTransactionManager.class)), Clock.fixed(NOW, ZoneOffset.UTC));

        UserFacts facts = UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known("2026-12-31"))
                .with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE"))
                .with(FactKey.DEPOSIT_INSURANCE, FactAnswer.unknown());
        when(mapper.findCase(CASE)).thenReturn(Optional.of(new ConsultationCaseRow(CASE, 7L, ConsultationStatus.ANALYZING, 3,
                json.writeFacts(facts), null, STARTED, STARTED)));
        when(leaseService.findForConsultation(7L)).thenReturn(Optional.of(new LeaseFactsForConsultation(7L, 11L,
                48_000_000L, 40_000_000L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), LocalDate.of(2025, 1, 2), null)));
        when(retriever.retrieve(any())).thenReturn(List.of(ARTICLE));
        when(analyzer.modelVersion()).thenReturn("test-model");
    }

    static AnalyzerOutput output(String quote) {
        return new AnalyzerOutput(Judgement.NEEDS_MORE_INFO, "요약", List.of(FactKey.REMAINING), List.of(), List.of(), List.of(),
                List.of(), List.of(new CitationDraft(101L, quote)));
    }

    @Test
    void 검증된_결과와_인용을_저장하고_COMPLETED로_바꾼다() {
        when(analyzer.analyze(any(), any())).thenReturn(output("보증금을 반환받을 때까지는 임대차관계가 존속되는 것으로 본다"));
        when(mapper.completeAnalysis(eq(CASE), eq(STARTED), any())).thenReturn(1);
        doAnswer(inv -> {
            inv.<AiAnalysisRow>getArgument(0).setAnalysisId(31L);
            return null;
        }).when(mapper).insertAnalysis(any());

        runner.run(REQUEST);

        ArgumentCaptor<AiAnalysisRow> saved = ArgumentCaptor.forClass(AiAnalysisRow.class);
        verify(mapper).insertAnalysis(saved.capture());
        assertThat(saved.getValue().getCaseRevision()).isEqualTo(3);
        assertThat(saved.getValue().getLeaseVersionId()).isEqualTo(11L);
        assertThat(saved.getValue().getModelVersion()).isEqualTo("test-model");
        assertThat(saved.getValue().getInputSnapshot()).contains("\"remaining\":8000000");
        assertThat(saved.getValue().getResult()).contains("\"remaining\":8000000").contains("\"disclaimer\"");
        verify(mapper).insertCitation(eq(31L), eq(101L), anyString());
        verify(mapper, never()).failAnalysis(anyLong(), any(), any(), any());
    }

    @Test
    void 원문과_맞는_인용이_없으면_CITATION_UNVERIFIED로_실패한다() {
        when(analyzer.analyze(any(), any())).thenReturn(output("보증금은 언제나 전액 돌려받을 수 있다고 본다"));

        runner.run(REQUEST);

        verify(mapper).failAnalysis(eq(CASE), eq(STARTED), eq(FailureCode.CITATION_UNVERIFIED), any());
        verify(mapper, never()).insertAnalysis(any());
    }

    @Test
    void 모델_호출이_실패하면_AI_UNAVAILABLE로_실패한다() {
        when(analyzer.analyze(any(), any())).thenThrow(new IllegalStateException("connection refused"));

        runner.run(REQUEST);

        verify(mapper).failAnalysis(eq(CASE), eq(STARTED), eq(FailureCode.AI_UNAVAILABLE), any());
    }

    @Test
    void 그사이_재분석이_시작됐으면_아무것도_하지_않는다() {
        AnalysisRequested stale = new AnalysisRequested(CASE, STARTED.minusSeconds(30));

        runner.run(stale);

        verifyNoInteractions(analyzer);
        verify(mapper, never()).failAnalysis(anyLong(), any(), any(), any());
    }

    @Test
    void 저장_직전에_상태가_바뀌었으면_결과를_버린다() {
        when(analyzer.analyze(any(), any())).thenReturn(output("보증금을 반환받을 때까지는 임대차관계가 존속되는 것으로 본다"));
        when(mapper.completeAnalysis(eq(CASE), eq(STARTED), any())).thenReturn(0);

        runner.run(REQUEST);

        verify(mapper, never()).insertAnalysis(any());
        verify(mapper, never()).failAnalysis(anyLong(), any(), any(), any());
    }
}
