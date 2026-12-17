package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;

@Schema(name = "ReminderItem",
        description = "계약 만료 알림 한 건 (앱 안 알림, OQ-07). 종료일 60·30·7일 전 한국 시각 오전 9시에 도착합니다.",
        requiredProperties = {"reminderId", "leaseId", "homeCard", "endDate", "daysBefore", "dueAt", "arrived", "daysLeft"})
public record ReminderItem(
        @Schema(example = "12") long reminderId,
        @Schema(example = "3") long leaseId,
        HomeCardSummary homeCard,
        @Schema(description = "현재 계약 종료일", example = "2027-02-28") LocalDate endDate,
        @Schema(description = "종료일 며칠 전 알림인지 (60, 30, 7)", example = "30") int daysBefore,
        @Schema(description = "알림 도착 시각 (UTC)", example = "2027-01-29T00:00:00Z") Instant dueAt,
        @Schema(description = "도착 시각이 지났으면 true (받은 알림), 아니면 예정된 알림") boolean arrived,
        @Schema(description = "오늘(한국 날짜)부터 종료일까지 남은 날 수. 지났으면 음수 (D-day 표시용)", example = "73") long daysLeft) {
}
