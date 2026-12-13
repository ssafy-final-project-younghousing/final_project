package com.youthhousing.refund.persistence;

import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Feature 4 반환 기록. 모든 호출은 계약 행 잠금(LeaseService.lockOwnedLeaseForRefund) 뒤에 한다.
 * 잠금을 기다린 뒤 첫 일반 SELECT가 스냅샷을 만들므로, 앞서 커밋된 같은 키의 기록도 보인다.
 */
@Mapper
public interface RefundMapper {

    Optional<RefundRecord> findByRequestKey(@Param("leaseId") long leaseId, @Param("requestKey") String requestKey);

    long sumByLease(@Param("leaseId") long leaseId);

    int insert(RefundRecord record);

    /** 해당 계약의 기록일 때만 지운다. 지운 행 수(0 또는 1)를 돌려준다. */
    int deleteByIdAndLease(@Param("refundId") long refundId, @Param("leaseId") long leaseId);
}
