package com.youthhousing.consultation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.event.UserWithdrawn;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.persistence.ChatExchangeMapper;
import com.youthhousing.consultation.persistence.ChatExchangeRow;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ConsultationChatHistoryTest {
    private final ChatExchangeMapper mapper = mock(ChatExchangeMapper.class);
    private final ConsultationService consultations = mock(ConsultationService.class);
    private final ConsultationChatHistory history = new ConsultationChatHistory(mapper, consultations,
        JsonMapper.builder().build(), Clock.fixed(Instant.parse("2026-12-21T01:00:00Z"), ZoneOffset.UTC));
    private final AnalysisInput input = new AnalysisInput(7, 1, 8, 48000000, 8000000, List.of());

    @Test
    void 모델_호출중_사실이나_반환액이_바뀌면_저장하지_않는다() {
        when(consultations.followupInput(1, 7)).thenReturn(new AnalysisInput(7, 1, 8, 48000000, 7000000, List.of()));
        assertThatThrownBy(() -> history.save(1, input, "key", "질문", new ConsultationFollowupService.Reply("답", List.of(), "test")))
            .extracting("errorCode").isEqualTo(ErrorCode.CONSULTATION_STATE_CONFLICT);
        verify(mapper, never()).insert(any());
    }

    @Test
    void 동일키의_내용이나_사실버전이_바뀌면_기존답변을_돌려주지_않는다() {
        when(mapper.findRequest(1, 7, "key")).thenReturn(row());
        assertThat(history.cached(1, 7, "key", "질문", history.contextVersion(input)).answer()).isEqualTo("답변");
        assertThatThrownBy(() -> history.cached(1, 7, "key", "변경 질문", history.contextVersion(input)))
            .extracting("errorCode").isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThatThrownBy(() -> history.cached(1, 7, "key", "질문", "changed"))
            .extracting("errorCode").isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
    }

    @Test
    void 탈퇴하면_해당계정의_대화본문을_삭제한다() {
        history.onWithdrawal(new UserWithdrawn(1));
        verify(mapper).deleteByUser(1);
        verifyNoMoreInteractions(mapper);
    }

    private ChatExchangeRow row() {
        return new ChatExchangeRow(9L, 1L, 7L, history.contextVersion(input), "key", "질문", "답변", "[]", "test",
            "ANSWERED", LocalDateTime.of(2026, 12, 21, 1, 0));
    }
}
