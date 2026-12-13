package com.youthhousing.refund.application;

import com.youthhousing.common.api.ApiFieldError;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.lease.application.LeaseService;
import com.youthhousing.refund.api.dto.RefundCreateRequest;
import com.youthhousing.refund.api.dto.RefundResult;
import com.youthhousing.refund.persistence.RefundMapper;
import com.youthhousing.refund.persistence.RefundRecord;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Feature 4 보증금 반환 기록 (B-07). 규칙 근거는 feat4 결정 로그와 consultation-erd.md.
 * <ul>
 *   <li>반환 누계·미반환액은 서버만 계산한다 (DEC-28)</li>
 *   <li>Idempotency-Key 필수, refund.request_key에 저장 (DEC-29, DEC-43)</li>
 *   <li>계약 행을 잠근 뒤 미반환액을 검증한다 (OQ-09). 같은 계약의 반환 기록·삭제·보증금 수정이 한 줄로 처리된다.</li>
 * </ul>
 */
@Service
@Transactional
public class RefundService {

    static final int MAX_IDEMPOTENCY_KEY_LENGTH = 80;
    /** "오늘"은 사용자 기준인 한국 날짜다. DB·Clock은 UTC. */
    static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");

    private final RefundMapper refundMapper;
    private final LeaseService leaseService;
    private final Clock clock;

    public RefundService(RefundMapper refundMapper, LeaseService leaseService, Clock clock) {
        this.refundMapper = refundMapper;
        this.leaseService = leaseService;
        this.clock = clock;
    }

    /** POST /api/leases/{leaseId}/refunds */
    public RefundResult create(long userId, long leaseId, String idempotencyKey, RefundCreateRequest request) {
        validateIdempotencyKey(idempotencyKey);
        if (request.paidOn().isAfter(LocalDate.now(clock.withZone(SERVICE_ZONE)))) {
            throw BusinessException.field(ErrorCode.REFUND_VALIDATION, "paidOn", "오늘 이후 날짜는 입력할 수 없습니다.");
        }

        long deposit = leaseService.lockOwnedLeaseForRefund(userId, leaseId);  // 계약 행 잠금 + 소유자 확인

        var previous = refundMapper.findByRequestKey(leaseId, idempotencyKey);
        if (previous.isPresent()) {
            return replay(previous.get(), request, leaseId, deposit);
        }

        long totalBefore = refundMapper.sumByLease(leaseId);
        long remaining = deposit - totalBefore;
        if (request.amount() > remaining) {
            throw BusinessException.field(ErrorCode.REFUND_EXCEEDS_REMAINING, "amount",
                    "미반환액 " + remaining + "원을 넘을 수 없습니다.");
        }

        RefundRecord record = new RefundRecord(null, leaseId, request.amount(), request.paidOn(), idempotencyKey,
                LocalDateTime.now(clock));
        refundMapper.insert(record);
        long total = totalBefore + request.amount();
        return new RefundResult(record.getRefundId(), total, deposit - total);
    }

    /** DELETE /api/leases/{leaseId}/refunds/{refundId} — 오입력 삭제 (물리 삭제, DEC-49) */
    public void delete(long userId, long leaseId, long refundId) {
        leaseService.lockOwnedLeaseForRefund(userId, leaseId);
        if (refundMapper.deleteByIdAndLease(refundId, leaseId) == 0) {
            throw new BusinessException(ErrorCode.REFUND_NOT_FOUND);
        }
    }

    /** 같은 키 + 같은 본문이면 처음 기록의 refundId와 현재 누계를 돌려준다. 다른 본문이면 409. */
    private RefundResult replay(RefundRecord previous, RefundCreateRequest request, long leaseId, long deposit) {
        boolean sameBody = Objects.equals(previous.getAmount(), request.amount())
                && Objects.equals(previous.getPaidOn(), request.paidOn());
        if (!sameBody) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        long total = refundMapper.sumByLease(leaseId);
        return new RefundResult(previous.getRefundId(), total, deposit - total);
    }

    private static void validateIdempotencyKey(String key) {
        String reason = null;
        if (key == null || key.isBlank()) {
            reason = "반환금 기록에는 Idempotency-Key 헤더가 필요합니다.";
        } else if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            reason = "최대 80자입니다.";
        }
        if (reason != null) {
            throw new BusinessException(ErrorCode.REFUND_VALIDATION, List.of(new ApiFieldError("Idempotency-Key", reason)));
        }
    }
}
