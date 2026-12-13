package com.youthhousing.refund.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.refund.api.dto.RefundResult;
import com.youthhousing.refund.application.RefundService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RefundController.class)
class RefundControllerTest {

    static final String BODY = """
            {"paidOn": "2026-12-13", "amount": 40000000}
            """;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    RefundService refundService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    @BeforeEach
    void loggedInAsUser1() {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(1L));
    }

    @Test
    void 기록은_201과_누계_미반환액을_돌려준다() throws Exception {
        when(refundService.create(eq(1L), eq(7L), eq("k1"), any())).thenReturn(new RefundResult(3L, 40_000_000L, 8_000_000L));

        mockMvc.perform(post("/api/leases/7/refunds").header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.refundId").value(3))
                .andExpect(jsonPath("$.data.totalRefunded").value(40000000))
                .andExpect(jsonPath("$.data.remaining").value(8000000))
                .andExpect(jsonPath("$.meta.requestId").isNotEmpty());
    }

    @Test
    void Idempotency_Key_헤더가_없으면_400_REFUND_VALIDATION() throws Exception {
        mockMvc.perform(post("/api/leases/7/refunds").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("REFUND_VALIDATION"))
                .andExpect(jsonPath("$.error.fields[0].field").value("Idempotency-Key"));
    }

    @Test
    void 금액이_0이거나_날짜가_없으면_400_REFUND_VALIDATION과_필드별_사유() throws Exception {
        mockMvc.perform(post("/api/leases/7/refunds").header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("REFUND_VALIDATION"))
                .andExpect(jsonPath("$.error.fields[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("amount", "paidOn")));
    }

    @Test
    void 미반환액_초과는_400_REFUND_EXCEEDS_REMAINING() throws Exception {
        when(refundService.create(eq(1L), eq(7L), eq("k1"), any())).thenThrow(
                BusinessException.field(ErrorCode.REFUND_EXCEEDS_REMAINING, "amount", "미반환액 8000000원을 넘을 수 없습니다."));

        mockMvc.perform(post("/api/leases/7/refunds").header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("REFUND_EXCEEDS_REMAINING"))
                .andExpect(jsonPath("$.error.fields[0].field").value("amount"));
    }

    @Test
    void 삭제는_204() throws Exception {
        mockMvc.perform(delete("/api/leases/7/refunds/3")).andExpect(status().isNoContent());
    }

    @Test
    void 없는_기록_삭제는_404_REFUND_NOT_FOUND() throws Exception {
        doThrow(new BusinessException(ErrorCode.REFUND_NOT_FOUND)).when(refundService).delete(1L, 7L, 3L);

        mockMvc.perform(delete("/api/leases/7/refunds/3"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("REFUND_NOT_FOUND"));
    }

    @Test
    void 인증이_없으면_401() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/leases/7/refunds/3"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));
    }
}
