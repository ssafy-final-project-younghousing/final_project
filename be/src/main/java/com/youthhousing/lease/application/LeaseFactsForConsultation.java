package com.youthhousing.lease.application;

import java.time.LocalDate;

/**
 * Feature 4 상담이 자동으로 채우는 계약 값 (현재 조건 + 반환 합계 + 입주 체크).
 * 상담은 이 값을 저장하지 않고 조회할 때마다 다시 읽는다. 분석할 때만 ai_analysis.input_snapshot에 고정한다.
 *
 * @param moveInReportDate 입주 체크 MOVE_IN_REPORT. 입력하지 않았으면 null
 * @param fixedDate        입주 체크 FIXED_DATE. 입력하지 않았으면 null
 */
public record LeaseFactsForConsultation(long leaseId, long leaseVersionId, long deposit, long totalRefunded,
                                        LocalDate startDate, LocalDate endDate,
                                        LocalDate moveInReportDate, LocalDate fixedDate) {

    public long remaining() {
        return deposit - totalRefunded;
    }
}
