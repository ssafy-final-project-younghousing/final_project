package com.youthhousing.consultation.domain;

import java.time.LocalDate;

/**
 * 서버가 Feature 3 데이터에서 자동으로 채우는 사실. 조회할 때마다 다시 읽는다 (consultation-erd.md "사실 수집").
 *
 * @param moveInReportDate 입주 체크 전입신고일. B-04에서 입력하지 않았으면 null → 사용자에게 묻는다
 * @param fixedDate        입주 체크 확정일자. 위와 같음
 */
public record AutoFacts(long leaseVersionId, long deposit, long remaining, LocalDate leaseStartDate,
                        LocalDate leaseEndDate, LocalDate moveInReportDate, LocalDate fixedDate) {
}
