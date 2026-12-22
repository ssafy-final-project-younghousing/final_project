package com.youthhousing.lease.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 알림 목록 조회용: reminder + 계약 이력 + 계약 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReminderRow {
    private Long reminderId;
    private Long leaseId;
    private Long homeId;
    private Long leaseVersionId;
    private LocalDate endDate;
    private LocalDateTime dueAt;
    private String status;
}
