package com.youthhousing.refund.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** refund 테이블 한 행 (V200). request_key에는 Idempotency-Key 헤더 값을 저장한다 (DEC-43). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundRecord {
    private Long refundId;
    private Long leaseId;
    private Long amount;
    private LocalDate paidOn;
    private String requestKey;
    private LocalDateTime createdAt;
}
