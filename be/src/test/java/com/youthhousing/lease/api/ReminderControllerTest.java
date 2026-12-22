package com.youthhousing.lease.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.youthhousing.common.auth.AuthUserResolver;
import com.youthhousing.lease.api.dto.HomeCardSummary;
import com.youthhousing.lease.api.dto.ReminderItem;
import com.youthhousing.lease.application.ReminderService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReminderController.class)
class ReminderControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ReminderService reminderService;

    @MockitoBean
    AuthUserResolver authUserResolver;

    @Test
    void 내_알림_목록을_items로_돌려준다() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.of(1L));
        when(reminderService.listMine(1L)).thenReturn(List.of(new ReminderItem(5L, 7L,
                new HomeCardSummary(1L, "○○빌라", "대전광역시 서구 ○○로 12", 50_000_000L, false),
                LocalDate.of(2027, 1, 16), 30, Instant.parse("2026-12-17T00:00:00Z"), true, 30L)));

        mockMvc.perform(get("/api/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].reminderId").value(5))
                .andExpect(jsonPath("$.data.items[0].endDate").value("2027-01-16"))
                .andExpect(jsonPath("$.data.items[0].dueAt").value("2026-12-17T00:00:00Z"))
                .andExpect(jsonPath("$.data.items[0].arrived").value(true))
                .andExpect(jsonPath("$.data.items[0].daysLeft").value(30));
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        when(authUserResolver.resolve(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/reminders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_REQUIRED"));
    }
}
