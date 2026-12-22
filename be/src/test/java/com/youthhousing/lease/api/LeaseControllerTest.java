package com.youthhousing.lease.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.lease.api.dto.LeaseVersionResult;
import com.youthhousing.lease.api.dto.MoveInCheckView;
import com.youthhousing.lease.application.LeaseService;
import com.youthhousing.lease.domain.CheckType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LeaseController.class)
class LeaseControllerTest {

    static final String CREATE_BODY = """
            {"homeCardId": 1, "deposit": 48000000, "monthlyRent": 0, "startDate": "2025-01-01", "endDate": "2026-12-31"}
            """;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    LeaseService leaseService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    @BeforeEach
    void loggedInAsUser1() {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(1L));
    }

    @Test
    void 계약_등록은_201과_Location_그리고_성공_봉투를_돌려준다() throws Exception {
        when(leaseService.create(eq(1L), eq("key-1"), any())).thenReturn(new LeaseVersionResult(7L, 11L, 1, 0));

        mockMvc.perform(post("/api/leases")
                        .header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/leases/7"))
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.data.leaseId").value(7))
                .andExpect(jsonPath("$.data.revision").value(0))
                .andExpect(jsonPath("$.meta.status").value("NORMAL"))
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty())
                .andExpect(jsonPath("$.meta.asOf").isEmpty());
    }

    @Test
    void 경로_변수_제약이_있는_PATCH도_본문_오류는_필드_이름으로_돌려준다() throws Exception {
        // @Positive leaseId가 있으면 본문 오류가 HandlerMethodValidationException으로 온다. field가 "request"면 안 된다.
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/leases/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deposit\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("LEASE_VALIDATION"))
                .andExpect(jsonPath("$.error.fields[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("revision", "deposit")));
    }

    @Test
    void 필수값이_빠지면_400_LEASE_VALIDATION과_필드별_사유() throws Exception {
        mockMvc.perform(post("/api/leases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"homeCardId\": 1, \"deposit\": -1, \"monthlyRent\": 0, \"startDate\": \"2025-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("LEASE_VALIDATION"))
                .andExpect(jsonPath("$.error.fields[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("deposit", "endDate")));
    }

    @Test
    void 날짜_형식이_틀리면_400_LEASE_VALIDATION() throws Exception {
        mockMvc.perform(post("/api/leases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY.replace("2025-01-01", "2025/01/01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("LEASE_VALIDATION"));
    }

    @Test
    void 로그인하지_않으면_401_AUTH_REQUIRED() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/leases"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));
    }

    @Test
    void 서비스가_LEASE_NOT_FOUND를_던지면_404_오류_봉투() throws Exception {
        when(leaseService.get(1L, 99L)).thenThrow(new BusinessException(ErrorCode.LEASE_NOT_FOUND));

        mockMvc.perform(get("/api/leases/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("LEASE_NOT_FOUND"))
                .andExpect(jsonPath("$.error.requestId").isNotEmpty())
                .andExpect(jsonPath("$.error.fields").doesNotExist());
    }

    @Test
    void DB에_연결할_수_없으면_503_SERVICE_UNAVAILABLE() throws Exception {
        when(leaseService.listMine(1L)).thenThrow(
                new org.springframework.transaction.CannotCreateTransactionException("Could not open JDBC Connection"));

        mockMvc.perform(get("/api/leases"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("SERVICE_UNAVAILABLE"));
    }

    @Test
    void 경로의_leaseId가_0이면_400() throws Exception {
        mockMvc.perform(get("/api/leases/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("LEASE_VALIDATION"));
    }

    @Test
    void 없는_체크_항목이면_400() throws Exception {
        mockMvc.perform(put("/api/leases/7/checks/UNKNOWN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmedDate\": \"2025-01-02\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields[0].field").value("checkType"));
    }

    @Test
    void 입주_체크_저장은_200과_저장된_항목() throws Exception {
        when(leaseService.saveCheck(1L, 7L, CheckType.MOVE_IN_REPORT, LocalDate.of(2025, 1, 2)))
                .thenReturn(new MoveInCheckView(CheckType.MOVE_IN_REPORT, LocalDate.of(2025, 1, 2)));

        mockMvc.perform(put("/api/leases/7/checks/MOVE_IN_REPORT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"confirmedDate\": \"2025-01-02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkType").value("MOVE_IN_REPORT"))
                .andExpect(jsonPath("$.data.confirmedDate").value("2025-01-02"));
    }

    @Test
    void 계약_삭제는_204_본문_없음() throws Exception {
        mockMvc.perform(delete("/api/leases/7"))
                .andExpect(status().isNoContent());
    }

    @Test
    void 목록은_items로_감싼다() throws Exception {
        when(leaseService.listMine(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/leases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void 멱등_키_없이도_등록할_수_있다() throws Exception {
        when(leaseService.create(eq(1L), isNull(), any())).thenReturn(new LeaseVersionResult(8L, 12L, 1, 0));

        mockMvc.perform(post("/api/leases").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isCreated());
    }
}
