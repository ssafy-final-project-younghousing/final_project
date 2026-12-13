package com.youthhousing.lease.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** lease_version 테이블 한 행 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaseVersionRow {
    private Long leaseVersionId;
    private Long leaseId;
    private Integer versionNo;
    private Long deposit;
    private Long monthlyRent;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
