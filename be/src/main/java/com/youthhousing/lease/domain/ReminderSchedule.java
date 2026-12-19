package com.youthhousing.lease.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

/**
 * 만료 알림 일정 (OQ-07 결정: 앱 안 알림만, 외부 발송 없음).
 * 계약 종료일 60·30·7일 전 한국 시각 오전 9시에 알림이 도착한다. 이미 지난 시점은 등록하지 않는다.
 * DB 시각은 UTC로 저장하므로 due_at도 UTC로 바꿔 돌려준다.
 */
public final class ReminderSchedule {

    public static final List<Integer> DAYS_BEFORE = List.of(60, 30, 7);
    public static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    static final LocalTime DELIVERY_TIME = LocalTime.of(9, 0);

    private ReminderSchedule() {
    }

    /** 종료일 기준 알림 시각(UTC) 중 now(UTC)보다 뒤인 것만, 이른 순서로 */
    public static List<LocalDateTime> dueTimes(LocalDate endDate, LocalDateTime nowUtc) {
        return DAYS_BEFORE.stream()
                .map(days -> dueAt(endDate, days))
                .filter(due -> due.isAfter(nowUtc))
                .sorted()
                .toList();
    }

    static LocalDateTime dueAt(LocalDate endDate, int daysBefore) {
        return endDate.minusDays(daysBefore).atTime(DELIVERY_TIME)
                .atZone(KOREA).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    /** 알림 시각(UTC)이 종료일 며칠 전인지 (한국 날짜 기준) */
    public static int daysBefore(LocalDate endDate, LocalDateTime dueAtUtc) {
        LocalDate dueDate = dueAtUtc.atOffset(ZoneOffset.UTC).atZoneSameInstant(KOREA).toLocalDate();
        return (int) (endDate.toEpochDay() - dueDate.toEpochDay());
    }
}
