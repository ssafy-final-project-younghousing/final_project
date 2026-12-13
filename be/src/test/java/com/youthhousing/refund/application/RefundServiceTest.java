package com.youthhousing.refund.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.lease.application.LeaseService;
import com.youthhousing.refund.api.dto.RefundCreateRequest;
import com.youthhousing.refund.api.dto.RefundResult;
import com.youthhousing.refund.persistence.RefundMapper;
import com.youthhousing.refund.persistence.RefundRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RefundServiceTest {

    static final long USER = 1L;
    static final long LEASE = 7L;
    static final long DEPOSIT = 48_000_000L;
    /** UTC 2026-12-13 16:00 = 한국 2026-12-14 01:00. "오늘"은 한국 날짜 12-14여야 한다. */
    static final Instant NOW = Instant.parse("2026-12-13T16:00:00Z");

    RefundMapper mapper;
    LeaseService leaseService;
    RefundService service;

    @BeforeEach
    void setUp() {
        mapper = mock(RefundMapper.class);
        leaseService = mock(LeaseService.class);
        service = new RefundService(mapper, leaseService, Clock.fixed(NOW, ZoneOffset.UTC));
        when(leaseService.lockOwnedLeaseForRefund(USER, LEASE)).thenReturn(DEPOSIT);
    }

    static RefundCreateRequest request(long amount) {
        return new RefundCreateRequest(LocalDate.of(2026, 12, 13), amount);
    }

    static Consumer<BusinessException> error(ErrorCode code, String field) {
        return e -> {
            assertThat(e.errorCode()).isEqualTo(code);
            if (field != null) {
                assertThat(e.fields()).extracting("field").containsExactly(field);
            }
        };
    }

    void givenInsertAssignsId(long refundId) {
        doAnswer(inv -> {
            inv.<RefundRecord>getArgument(0).setRefundId(refundId);
            return 1;
        }).when(mapper).insert(any());
    }

    @Nested
    class 기록 {

        @Test
        void 계약을_잠근_뒤_저장하고_누계와_미반환액을_돌려준다() {
            when(mapper.findByRequestKey(LEASE, "k1")).thenReturn(Optional.empty());
            when(mapper.sumByLease(LEASE)).thenReturn(0L);
            givenInsertAssignsId(3L);

            RefundResult result = service.create(USER, LEASE, "k1", request(40_000_000L));

            assertThat(result).isEqualTo(new RefundResult(3L, 40_000_000L, 8_000_000L));
            var order = inOrder(leaseService, mapper);
            order.verify(leaseService).lockOwnedLeaseForRefund(USER, LEASE);   // 잠금이 먼저
            order.verify(mapper).findByRequestKey(LEASE, "k1");
            order.verify(mapper).insert(any());
        }

        @Test
        void 미반환액과_같은_금액까지는_기록할_수_있다() {
            when(mapper.findByRequestKey(LEASE, "k1")).thenReturn(Optional.empty());
            when(mapper.sumByLease(LEASE)).thenReturn(40_000_000L);
            givenInsertAssignsId(4L);

            assertThat(service.create(USER, LEASE, "k1", request(8_000_000L)).remaining()).isZero();
        }

        @Test
        void 미반환액보다_크면_REFUND_EXCEEDS_REMAINING() {
            when(mapper.findByRequestKey(LEASE, "k1")).thenReturn(Optional.empty());
            when(mapper.sumByLease(LEASE)).thenReturn(40_000_000L);

            assertThatThrownBy(() -> service.create(USER, LEASE, "k1", request(8_000_001L)))
                    .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.REFUND_EXCEEDS_REMAINING, "amount"));
            verify(mapper, never()).insert(any());
        }

        @Test
        void 같은_키_같은_본문이면_새로_저장하지_않고_처음_refundId를_돌려준다() {
            when(mapper.findByRequestKey(LEASE, "k1")).thenReturn(Optional.of(
                    new RefundRecord(3L, LEASE, 40_000_000L, LocalDate.of(2026, 12, 13), "k1", null)));
            when(mapper.sumByLease(LEASE)).thenReturn(40_000_000L);

            assertThat(service.create(USER, LEASE, "k1", request(40_000_000L)))
                    .isEqualTo(new RefundResult(3L, 40_000_000L, 8_000_000L));
            verify(mapper, never()).insert(any());
        }

        @Test
        void 같은_키_다른_본문이면_IDEMPOTENCY_CONFLICT() {
            when(mapper.findByRequestKey(LEASE, "k1")).thenReturn(Optional.of(
                    new RefundRecord(3L, LEASE, 40_000_000L, LocalDate.of(2026, 12, 13), "k1", null)));

            assertThatThrownBy(() -> service.create(USER, LEASE, "k1", request(30_000_000L)))
                    .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.IDEMPOTENCY_CONFLICT, null));
        }

        @Test
        void 키가_없거나_비었거나_80자를_넘으면_400() {
            for (String key : new String[] {null, " ", "k".repeat(81)}) {
                assertThatThrownBy(() -> service.create(USER, LEASE, key, request(1L)))
                        .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.REFUND_VALIDATION, "Idempotency-Key"));
            }
            verify(leaseService, never()).lockOwnedLeaseForRefund(anyLong(), anyLong());
        }

        @Test
        void 오늘은_한국_날짜로_판단한다() {
            when(mapper.findByRequestKey(any(Long.class), any())).thenReturn(Optional.empty());
            when(mapper.sumByLease(LEASE)).thenReturn(0L);
            givenInsertAssignsId(5L);

            // UTC로는 12-13이지만 한국은 이미 12-14 → 12-14는 허용
            service.create(USER, LEASE, "k-today", new RefundCreateRequest(LocalDate.of(2026, 12, 14), 1L));

            assertThatThrownBy(() -> service.create(USER, LEASE, "k-tomorrow",
                    new RefundCreateRequest(LocalDate.of(2026, 12, 15), 1L)))
                    .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.REFUND_VALIDATION, "paidOn"));
        }

        @Test
        void 남의_계약이면_잠금_단계의_404를_그대로_전달한다() {
            when(leaseService.lockOwnedLeaseForRefund(USER, 99L)).thenThrow(new BusinessException(ErrorCode.LEASE_NOT_FOUND));

            assertThatThrownBy(() -> service.create(USER, 99L, "k1", request(1L)))
                    .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.LEASE_NOT_FOUND, null));
            verify(mapper, never()).insert(any());
        }
    }

    @Nested
    class 삭제 {

        @Test
        void 계약을_잠근_뒤_해당_계약의_기록만_지운다() {
            when(mapper.deleteByIdAndLease(3L, LEASE)).thenReturn(1);

            service.delete(USER, LEASE, 3L);

            var order = inOrder(leaseService, mapper);
            order.verify(leaseService).lockOwnedLeaseForRefund(USER, LEASE);
            order.verify(mapper).deleteByIdAndLease(3L, LEASE);
        }

        @Test
        void 없거나_다른_계약의_기록이면_REFUND_NOT_FOUND() {
            when(mapper.deleteByIdAndLease(3L, LEASE)).thenReturn(0);

            assertThatThrownBy(() -> service.delete(USER, LEASE, 3L))
                    .isInstanceOfSatisfying(BusinessException.class, error(ErrorCode.REFUND_NOT_FOUND, null));
        }
    }
}
