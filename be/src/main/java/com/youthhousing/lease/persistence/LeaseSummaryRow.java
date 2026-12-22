package com.youthhousing.lease.persistence;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 계약 + 현재 조건(가장 큰 version_no) + 반환 합계를 한 번에 읽은 결과 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaseSummaryRow {
    private Long leaseId;
    private Long homeId;
    private Integer revision;
    private Long leaseVersionId;
    private Integer versionNo;
    private Long deposit;
    private Long monthlyRent;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long totalRefunded;
}
