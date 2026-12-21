package com.youthhousing.consultation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.consultation.api.dto.ConsultationAnswerRequest;
import com.youthhousing.consultation.api.dto.ConsultationFactsRequest;
import com.youthhousing.consultation.api.dto.ConsultationStartRequest;
import com.youthhousing.consultation.api.dto.ConsultationView;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.DepositInsurance;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactEntry;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactState;
import com.youthhousing.consultation.domain.FailureCode;
import com.youthhousing.consultation.domain.SeniorRights;
import com.youthhousing.consultation.domain.UserFacts;
import com.youthhousing.consultation.persistence.ConsultationCaseRow;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.lease.application.LeaseFactsForConsultation;
import com.youthhousing.lease.application.LeaseService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

class ConsultationServiceTest {

    static final long USER = 1L;
    static final long LEASE = 7L;
    static final long CASE = 21L;
    static final Instant NOW = Instant.parse("2026-12-17T03:00:00Z");
    static final LocalDateTime NOW_UTC = LocalDateTime.ofInstant(NOW, ZoneOffset.UTC);
    static final LeaseFactsForConsultation LEASE_FACTS = new LeaseFactsForConsultation(LEASE, 11L, 48_000_000L, 40_000_000L,
            LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), LocalDate.of(2025, 1, 2), LocalDate.of(2025, 1, 2));

    ConsultationMapper mapper;
    LeaseService leaseService;
    AnalysisRateLimiter rateLimiter;
    ApplicationEventPublisher events;
    ConsultationJson json;
    ConsultationService service;

    @BeforeEach
    void setUp() {
        mapper = mock(ConsultationMapper.class);
        leaseService = mock(LeaseService.class);
        rateLimiter = mock(AnalysisRateLimiter.class);
        events = mock(ApplicationEventPublisher.class);
        json = new ConsultationJson(JsonMapper.builder().build());
        service = new ConsultationService(mapper, leaseService, json, rateLimiter, events, Clock.fixed(NOW, ZoneOffset.UTC));
        when(leaseService.loadForConsultation(USER, LEASE)).thenReturn(LEASE_FACTS);
        when(mapper.findLatestAnalysis(anyLong())).thenReturn(Optional.empty());
    }

    void givenInsertAssignsId() {
        doAnswer(inv -> {
            inv.<ConsultationCaseRow>getArgument(0).setCaseId(CASE);
            return null;
        }).when(mapper).insertCase(any());
    }

    ConsultationCaseRow givenCase(ConsultationStatus status, int revision, UserFacts facts) {
        ConsultationCaseRow row = new ConsultationCaseRow(CASE, LEASE, status, revision, json.writeFacts(facts),
                status == ConsultationStatus.FAILED ? FailureCode.AI_TIMEOUT : null, NOW_UTC, NOW_UTC);
        when(mapper.findCase(CASE)).thenReturn(Optional.of(row));
        when(mapper.findCaseForUpdate(CASE)).thenReturn(Optional.of(row));
        return row;
    }

    static UserFacts movedOut() {
        return UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known("2026-12-31"))
                .with(FactKey.BUILDING_STATUS, FactAnswer.known("NORMAL"));
    }

    static FactEntry fact(ConsultationView view, FactKey key) {
        return view.facts().stream().filter(f -> f.key() == key).findFirst().orElseThrow();
    }

    @Nested
    class 시작 {

        @Test
        void 빠진_사실이_있으면_NEEDS_INFO와_첫_질문을_돌려주고_분석은_시작하지_않는다() {
            givenInsertAssignsId();

            ConsultationView view = service.start(USER, LEASE,
                    new ConsultationStartRequest(LocalDate.of(2026, 12, 31), SeniorRights.UNKNOWN, null));

            assertThat(view.status()).isEqualTo(ConsultationStatus.NEEDS_INFO);
            assertThat(view.revision()).isZero();
            assertThat(view.question().questionId()).isEqualTo(FactKey.BUILDING_STATUS);
            assertThat(view.pendingQuestionCount()).isEqualTo(3);   // 건물 상태, 근저당 설정일, 반환보증
            assertThat(fact(view, FactKey.SENIOR_RIGHTS).state()).isEqualTo(FactState.UNKNOWN);
            assertThat(fact(view, FactKey.REMAINING).value()).isEqualTo("8000000");
            verify(events, never()).publishEvent(any());
            verify(rateLimiter, never()).acquire(anyLong());
        }

        @Test
        void 시작_때_다른_사실을_다_알려도_건물_상태는_따로_묻는다() {
            givenInsertAssignsId();

            ConsultationView view = service.start(USER, LEASE,
                    new ConsultationStartRequest(LocalDate.of(2026, 12, 31), SeniorRights.NONE, DepositInsurance.JOINED));

            assertThat(view.status()).isEqualTo(ConsultationStatus.NEEDS_INFO);
            assertThat(view.question().questionId()).isEqualTo(FactKey.BUILDING_STATUS);
            assertThat(view.pendingQuestionCount()).isEqualTo(1);
            verify(rateLimiter, never()).acquire(anyLong());
            verify(events, never()).publishEvent(any());
        }

        @Test
        void 남의_계약이면_404_LEASE_NOT_FOUND() {
            when(leaseService.loadForConsultation(2L, LEASE)).thenThrow(new BusinessException(ErrorCode.LEASE_NOT_FOUND));

            assertThatThrownBy(() -> service.start(2L, LEASE, new ConsultationStartRequest(LocalDate.of(2026, 12, 31), null, null)))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_NOT_FOUND);
        }
    }

    @Nested
    class 답변 {

        @Test
        void 지금_질문에_답하면_revision을_올리고_다음_질문을_돌려준다() {
            givenCase(ConsultationStatus.NEEDS_INFO, 0, movedOut());
            when(mapper.updateAnswer(eq(CASE), anyString(), eq(ConsultationStatus.NEEDS_INFO), eq(0), eq(NOW_UTC))).thenReturn(1);

            ConsultationView view = service.answer(USER, CASE, new ConsultationAnswerRequest(FactKey.SENIOR_RIGHTS, "EXISTS", false));

            assertThat(view.revision()).isEqualTo(1);
            assertThat(view.question().questionId()).isEqualTo(FactKey.SENIOR_MORTGAGE_DATE);
            assertThat(fact(view, FactKey.SENIOR_RIGHTS).value()).isEqualTo("EXISTS");
            verify(events, never()).publishEvent(any());
        }

        @Test
        void 마지막_답이면_ANALYZING으로_바꾸고_분석_이벤트를_낸다() {
            givenCase(ConsultationStatus.NEEDS_INFO, 2, movedOut()
                    .with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE")));
            when(mapper.updateAnswer(eq(CASE), anyString(), eq(ConsultationStatus.ANALYZING), eq(2), eq(NOW_UTC))).thenReturn(1);

            ConsultationView view = service.answer(USER, CASE, new ConsultationAnswerRequest(FactKey.DEPOSIT_INSURANCE, null, true));

            assertThat(view.status()).isEqualTo(ConsultationStatus.ANALYZING);
            assertThat(view.revision()).isEqualTo(3);
            verify(rateLimiter).acquire(USER);
            verify(events).publishEvent(new AnalysisRequested(CASE, NOW_UTC));
        }

        @Test
        void 마지막_답에서_분석_한도를_넘으면_429이고_답을_저장하지_않는다() {
            givenCase(ConsultationStatus.NEEDS_INFO, 2, movedOut()
                    .with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE")));
            doThrow(new BusinessException(ErrorCode.AI_RATE_LIMITED)).when(rateLimiter).acquire(USER);

            assertThatThrownBy(() -> service.answer(USER, CASE, new ConsultationAnswerRequest(FactKey.DEPOSIT_INSURANCE, "JOINED", false)))
                    .extracting("errorCode").isEqualTo(ErrorCode.AI_RATE_LIMITED);
            verify(mapper, never()).updateAnswer(anyLong(), anyString(), any(), anyInt(), any());
        }

        @Test
        void 지금_묻지_않는_질문에_답하면_409() {
            givenCase(ConsultationStatus.NEEDS_INFO, 0, movedOut());

            assertThatThrownBy(() -> service.answer(USER, CASE, new ConsultationAnswerRequest(FactKey.DEPOSIT_INSURANCE, "JOINED", false)))
                    .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
            verify(mapper, never()).updateAnswer(anyLong(), anyString(), any(), anyInt(), any());
        }

        @Test
        void 질문_중이_아니면_409() {
            givenCase(ConsultationStatus.ANALYZING, 3, movedOut());

            assertThatThrownBy(() -> service.answer(USER, CASE, new ConsultationAnswerRequest(FactKey.SENIOR_RIGHTS, "NONE", false)))
                    .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }

        @Test
        void 남의_상담이거나_계약이_삭제됐으면_404_CONSULTATION_NOT_FOUND() {
            givenCase(ConsultationStatus.NEEDS_INFO, 0, movedOut());
            when(leaseService.loadForConsultation(2L, LEASE)).thenThrow(new BusinessException(ErrorCode.LEASE_NOT_FOUND));

            assertThatThrownBy(() -> service.answer(2L, CASE, new ConsultationAnswerRequest(FactKey.SENIOR_RIGHTS, "NONE", false)))
                    .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_NOT_FOUND);
        }
    }

    @Nested
    class 조회와_재분석 {

        @Test
        void 실패한_상담은_failure에_사유를_담는다() {
            givenCase(ConsultationStatus.FAILED, 3, movedOut());

            ConsultationView view = service.get(USER, CASE);

            assertThat(view.failure().code()).isEqualTo(FailureCode.AI_TIMEOUT);
            assertThat(view.question()).isNull();
        }

        @Test
        void 없는_상담은_404() {
            when(mapper.findCase(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.get(USER, 99L)).extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_NOT_FOUND);
        }

        @Test
        void 실패한_상담은_재분석할_수_있다() {
            givenCase(ConsultationStatus.FAILED, 3, movedOut());
            when(mapper.startAnalysis(CASE, NOW_UTC)).thenReturn(1);

            ConsultationView view = service.reanalyze(USER, CASE);

            assertThat(view.status()).isEqualTo(ConsultationStatus.ANALYZING);
            assertThat(view.failure()).isNull();
            verify(events).publishEvent(new AnalysisRequested(CASE, NOW_UTC));
        }

        @Test
        void 질문이_남은_상담과_분석_중인_상담은_재분석할_수_없다() {
            givenCase(ConsultationStatus.NEEDS_INFO, 0, movedOut());
            assertThatThrownBy(() -> service.reanalyze(USER, CASE))
                    .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);

            givenCase(ConsultationStatus.ANALYZING, 3, movedOut());
            assertThatThrownBy(() -> service.reanalyze(USER, CASE))
                    .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
            verify(rateLimiter, never()).acquire(anyLong());
        }
    }
    @Test
    void 저장_정보_수정은_이전_사용자_답변을_초기화하고_분석을_시작하지_않는다() {
        givenCase(ConsultationStatus.COMPLETED, 3, movedOut()
                .with(FactKey.SENIOR_MORTGAGE_DATE, FactAnswer.known("2024-01-01")));
        when(mapper.updateFacts(eq(CASE), anyString(), eq(3), eq(NOW_UTC))).thenReturn(1);
        ConsultationView view = service.updateFacts(USER, CASE, new ConsultationFactsRequest(3,
                LocalDate.of(2026, 12, 20), SeniorRights.NONE, DepositInsurance.UNKNOWN));
        assertThat(view.status()).isEqualTo(ConsultationStatus.NEEDS_INFO);
        assertThat(view.revision()).isEqualTo(4);
        assertThat(fact(view, FactKey.MOVE_OUT_DATE).value()).isEqualTo("2026-12-20");
        assertThat(fact(view, FactKey.SENIOR_MORTGAGE_DATE).state()).isEqualTo(FactState.MISSING);
        verify(rateLimiter, never()).acquire(anyLong());
        verify(events, never()).publishEvent(any(AnalysisRequested.class));
    }

    @Test
    void 오래된_revision이나_분석_중_수정은_거부한다() {
        var request = new ConsultationFactsRequest(2, LocalDate.of(2026, 12, 31), null, null);
        givenCase(ConsultationStatus.COMPLETED, 3, movedOut());
        assertThatThrownBy(() -> service.updateFacts(USER, CASE, request))
                .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
        givenCase(ConsultationStatus.ANALYZING, 2, movedOut());
        assertThatThrownBy(() -> service.updateFacts(USER, CASE, request))
                .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
        verify(mapper, never()).updateFacts(anyLong(), anyString(), anyInt(), any());
    }

}
