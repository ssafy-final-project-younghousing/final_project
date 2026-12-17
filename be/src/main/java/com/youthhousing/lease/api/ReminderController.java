package com.youthhousing.lease.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.api.ItemsResponse;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.lease.api.dto.ReminderItem;
import com.youthhousing.lease.application.ReminderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 3 · 만료 알림 (F3-FEAT-07, OQ-07: 앱 안 알림). 설계 원본은 static/openapi/feat3-feat4.yaml의 Reminders 태그. */
@Tag(name = "Reminders", description = """
        **Feature 3 · 만료 알림** (OQ-07 결정: 외부 발송 없이 앱 안에서만 보여 줍니다).
        계약을 등록·갱신하거나 종료일을 고치면 서버가 종료일 60·30·7일 전 오전 9시(한국 시각) 알림을 잡습니다.""")
@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Operation(operationId = "listMyReminders", summary = "내 알림 일정", description = """
            내 계약(삭제된 계약 제외)의 현재 이력에 걸린 알림을 알림 시각 순서로 돌려줍니다.
            arrived=true는 이미 도착한 알림, false는 예정된 알림입니다. 갱신 전 이력의 알림과 취소된 알림은 빠집니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공 (없으면 items: [])")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping
    public ApiEnvelope<ItemsResponse<ReminderItem>> listMine(@AuthUserId Long userId) {
        return ApiEnvelope.ok(new ItemsResponse<>(reminderService.listMine(userId)));
    }
}
