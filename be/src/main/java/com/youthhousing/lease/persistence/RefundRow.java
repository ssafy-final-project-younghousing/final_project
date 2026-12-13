package com.youthhousing.lease.persistence;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** refund 테이블 한 행 (계약 상세에 필요한 컬럼만) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundRow {
    private Long refundId;
    private LocalDate paidOn;
    private Long amount;
}
