package com.youthhousing.lease.persistence;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** lease 테이블 한 행 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaseRow {
    private Long leaseId;
    private Long homeId;
    private Integer revision;
    private String idempotencyKey;
    private String requestHash;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
