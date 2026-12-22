package com.youthhousing.consultation.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.consultation.api.dto.ConsultationSummary;
import com.youthhousing.consultation.api.dto.ConsultationView;
import com.youthhousing.consultation.application.ConsultationService;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactSheet;
import com.youthhousing.consultation.domain.Fixtures;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.QuestionPlanner;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConsultationController.class)
class ConsultationControllerTest {

    static final Instant AT = Instant.parse("2026-12-31T01:00:00Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ConsultationService consultationService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    @BeforeEach
    void loggedInAsUser1() {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(1L));
    }

    static ConsultationView needsInfo() {
        FactSheet sheet = new FactSheet(Fixtures.leaseWithChecks(), Fixtures.startedWith("2026-12-31")
                .with(FactKey.SENIOR_RIGHTS, FactAnswer.unknown()));
        var pending = QuestionPlanner.pending(sheet);
        return new ConsultationView(21L, 7L, ConsultationStatus.NEEDS_INFO, 0, sheet.entries(), pending.getFirst(),
                pending.size(), null, null, AT, AT);
    }

    @Test
    void 상담_시작은_201과_Location_첫_질문을_돌려준다() throws Exception {
        when(consultationService.start(eq(1L), eq(7L), any())).thenReturn(needsInfo());

        mockMvc.perform(post("/api/leases/7/consultations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moveOutDate\": \"2026-12-31\", \"seniorRights\": \"UNKNOWN\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/consultations/21"))
                .andExpect(jsonPath("$.data.status").value("NEEDS_INFO"))
                .andExpect(jsonPath("$.data.question.questionId").value("SENIOR_MORTGAGE_DATE"))
                .andExpect(jsonPath("$.data.question.answerType").value("DATE"))
                .andExpect(jsonPath("$.data.question.allowUnknown").value(true))
                .andExpect(jsonPath("$.data.question.notAfterToday").doesNotExist())
                .andExpect(jsonPath("$.data.facts[1].key").value("REMAINING"))
                .andExpect(jsonPath("$.data.facts[1].value").value("8000000"))
                .andExpect(jsonPath("$.data.analysis").isEmpty())
                .andExpect(jsonPath("$.data.createdAt").value("2026-12-31T01:00:00Z"))
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty());
    }

    @Test
    void 퇴거일이_없거나_선택지_밖의_값이면_400_CONSULTATION_VALIDATION() throws Exception {
        mockMvc.perform(post("/api/leases/7/consultations").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CONSULTATION_VALIDATION"))
                .andExpect(jsonPath("$.error.fields[0].field").value("moveOutDate"));

        mockMvc.perform(post("/api/leases/7/consultations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"moveOutDate\": \"2026-12-31\", \"seniorRights\": \"MAYBE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CONSULTATION_VALIDATION"));
    }

    @Test
    void 답변은_200이고_상태_충돌은_409() throws Exception {
        when(consultationService.answer(eq(1L), eq(21L), any())).thenReturn(needsInfo());
        mockMvc.perform(post("/api/consultations/21/answers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\": \"SENIOR_RIGHTS\", \"unknown\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.caseId").value(21));

        when(consultationService.answer(eq(1L), eq(22L), any()))
                .thenThrow(new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT));
        mockMvc.perform(post("/api/consultations/22/answers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\": \"SENIOR_RIGHTS\", \"unknown\": true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONSULTATION_STATE_CONFLICT"));
    }

    @Test
    void 답변에_unknown이_없으면_400() throws Exception {
        mockMvc.perform(post("/api/consultations/21/answers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\": \"SENIOR_RIGHTS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields[0].field").value("unknown"));
    }

    @Test
    void 재분석은_202_한도_초과는_429() throws Exception {
        when(consultationService.reanalyze(1L, 21L)).thenReturn(needsInfo());
        mockMvc.perform(post("/api/consultations/21/analyses"))
                .andExpect(status().isAccepted());

        when(consultationService.reanalyze(1L, 22L)).thenThrow(new BusinessException(ErrorCode.AI_RATE_LIMITED));
        mockMvc.perform(post("/api/consultations/22/analyses"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("AI_RATE_LIMITED"));
    }

    @Test
    void 조회_404와_목록() throws Exception {
        when(consultationService.get(1L, 99L)).thenThrow(new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        mockMvc.perform(get("/api/consultations/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("CONSULTATION_NOT_FOUND"));

        when(consultationService.list(1L, 7L)).thenReturn(List.of(
                new ConsultationSummary(21L, ConsultationStatus.COMPLETED, Judgement.CLAIMABLE, AT, AT),
                new ConsultationSummary(20L, ConsultationStatus.NEEDS_INFO, null, AT, AT)));
        mockMvc.perform(get("/api/leases/7/consultations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].judgement").value("CLAIMABLE"))
                .andExpect(jsonPath("$.data.items[1].judgement").isEmpty());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/consultations/21"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));
    }
}
