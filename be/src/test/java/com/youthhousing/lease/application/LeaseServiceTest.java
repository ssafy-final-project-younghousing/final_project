package com.youthhousing.lease.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.lease.api.dto.LeaseCreateRequest;
import com.youthhousing.lease.api.dto.LeaseDetail;
import com.youthhousing.lease.api.dto.LeasePatchRequest;
import com.youthhousing.lease.api.dto.LeaseSummary;
import com.youthhousing.lease.api.dto.LeaseVersionCreateRequest;
import com.youthhousing.lease.api.dto.LeaseVersionResult;
import com.youthhousing.lease.domain.CheckType;
import com.youthhousing.lease.persistence.LeaseMapper;
import com.youthhousing.lease.persistence.LeaseMapper.SummarySort;
import com.youthhousing.lease.persistence.LeaseRow;
import com.youthhousing.lease.persistence.LeaseSummaryRow;
import com.youthhousing.lease.persistence.LeaseVersionRow;
import com.youthhousing.lease.persistence.RefundRow;
import com.youthhousing.lease.port.HomeCardQueryPort;
import com.youthhousing.lease.port.HomeCardRef;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class LeaseServiceTest {

    static final long USER = 1L;
    static final long OTHER_USER = 2L;
    static final long HOME = 10L;
    static final long LEASE = 7L;
    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 13, 3, 0);

    LeaseMapper mapper;
    HomeCardQueryPort homeCards;
    LeaseService service;

    final HomeCardRef home = new HomeCardRef(HOME, USER, "대전 서구 ○○빌라", "대전광역시 서구 ○○로 12", 5_000, null);
    final HomeCardRef deletedHome = new HomeCardRef(HOME, USER, null, "대전광역시 서구 ○○로 12", 5_000,
            Instant.parse("2026-12-01T00:00:00Z"));

    @BeforeEach
    void setUp() {
        mapper = mock(LeaseMapper.class);
        homeCards = mock(HomeCardQueryPort.class);
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new LeaseService(mapper, homeCards, clock);
    }

    static LeaseCreateRequest createRequest() {
        return new LeaseCreateRequest(HOME, 48_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31));
    }

    static LeaseRow activeLease(int revision) {
        return new LeaseRow(LEASE, HOME, revision, null, null, null, NOW, NOW);
    }

    static LeaseVersionRow version(int versionNo, long deposit) {
        return new LeaseVersionRow(11L, LEASE, versionNo, deposit, 0L,
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), NOW, NOW);
    }

    /** insert 호출 시 DB가 키를 채우는 동작을 흉내 낸다 */
    void givenInsertAssignsIds() {
        doAnswer(inv -> {
            inv.<LeaseRow>getArgument(0).setLeaseId(LEASE);
            return null;
        }).when(mapper).insertLease(any());
        doAnswer(inv -> {
            inv.<LeaseVersionRow>getArgument(0).setLeaseVersionId(11L);
            return null;
        }).when(mapper).insertVersion(any());
    }

    @Nested
    @DisplayName("계약 등록 (POST /api/leases)")
    class Create {

        @Test
        void 계약과_첫_이력을_저장하고_revision_0을_돌려준다() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
            givenInsertAssignsIds();

            LeaseVersionResult result = service.create(USER, null, createRequest());

            assertThat(result).isEqualTo(new LeaseVersionResult(LEASE, 11L, 1, 0));
            verify(mapper).insertVersion(any(LeaseVersionRow.class));
            // 종료일 2026-12-31, 오늘 2026-12-13: 60·30일 전은 지났고 7일 전(12-24 09:00 KST = 00:00 UTC)만 남는다
            verify(mapper).insertReminders(11L, List.of(LocalDateTime.of(2026, 12, 24, 0, 0)), NOW);
        }

        @Test
        void 종료일이_시작일과_같으면_400() {
            var sameDay = new LeaseCreateRequest(HOME, 1L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 1));

            assertThatThrownBy(() -> service.create(USER, null, sameDay))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.errorCode()).isEqualTo(ErrorCode.LEASE_VALIDATION);
                        assertThat(e.fields()).extracting("field").containsExactly("endDate");
                    });
        }

        @Test
        void 타인_집_카드면_HOME_CARD_NOT_FOUND() {
            when(homeCards.findByIdForOwner(HOME, OTHER_USER)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(OTHER_USER, null, createRequest()))
                    .extracting("errorCode").isEqualTo(ErrorCode.HOME_CARD_NOT_FOUND);
        }

        @Test
        void 삭제된_집_카드에는_등록할_수_없다() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(deletedHome));

            assertThatThrownBy(() -> service.create(USER, null, createRequest()))
                    .extracting("errorCode").isEqualTo(ErrorCode.HOME_CARD_NOT_FOUND);
            verify(mapper, never()).insertLease(any());
        }

        @Test
        void 같은_키_같은_본문이면_새로_저장하지_않고_처음_결과를_돌려준다() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
            String hash = LeaseService.hash(createRequest());
            var previous = new LeaseRow(LEASE, HOME, 3, "key-1", hash, null, NOW, NOW);
            when(mapper.findByIdempotencyKey(HOME, "key-1")).thenReturn(Optional.of(previous));
            when(mapper.findVersion(LEASE, 1)).thenReturn(Optional.of(version(1, 48_000_000L)));

            LeaseVersionResult result = service.create(USER, "key-1", createRequest());

            assertThat(result).isEqualTo(new LeaseVersionResult(LEASE, 11L, 1, 0));
            verify(mapper, never()).insertLease(any());
        }

        @Test
        void 같은_키_다른_본문이면_IDEMPOTENCY_CONFLICT() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
            var previous = new LeaseRow(LEASE, HOME, 0, "key-1", "other-hash", null, NOW, NOW);
            when(mapper.findByIdempotencyKey(HOME, "key-1")).thenReturn(Optional.of(previous));

            assertThatThrownBy(() -> service.create(USER, "key-1", createRequest()))
                    .extracting("errorCode").isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
        }

        @Test
        void 동시_요청에서_진_쪽은_잠금_읽기로_이긴_쪽_결과를_재생한다() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
            when(mapper.findByIdempotencyKey(HOME, "key-1")).thenReturn(Optional.empty());
            doThrow(new DuplicateKeyException("uk_lease_idem")).when(mapper).insertLease(any());
            var winner = new LeaseRow(LEASE, HOME, 0, "key-1", LeaseService.hash(createRequest()), null, NOW, NOW);
            when(mapper.findByIdempotencyKeyLatest(HOME, "key-1")).thenReturn(Optional.of(winner));
            // 이긴 쪽의 첫 이력도 스냅샷 뒤에 커밋됐으므로 잠금 읽기로 읽어야 한다 (일반 읽기는 빈 결과)
            when(mapper.findVersionLatest(LEASE, 1)).thenReturn(Optional.of(version(1, 48_000_000L)));

            assertThat(service.create(USER, "key-1", createRequest()).leaseId()).isEqualTo(LEASE);
            verify(mapper, never()).findVersion(anyLong(), anyInt());
        }

        @Test
        void 키가_80자를_넘으면_400() {
            assertThatThrownBy(() -> service.create(USER, "k".repeat(81), createRequest()))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_VALIDATION);
        }
    }

    @Nested
    @DisplayName("조회")
    class Read {

        @Test
        void 상세는_미반환액을_서버에서_계산한다() {
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 0, 11L, 1,
                    48_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 40_000_000L)));
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
            when(mapper.findVersions(LEASE)).thenReturn(List.of(version(1, 48_000_000L)));
            when(mapper.findRefunds(LEASE)).thenReturn(List.of(new RefundRow(3L, LocalDate.of(2026, 12, 20), 40_000_000L)));

            LeaseDetail detail = service.get(USER, LEASE);

            assertThat(detail.totalRefunded()).isEqualTo(40_000_000L);
            assertThat(detail.remaining()).isEqualTo(8_000_000L);
            assertThat(detail.homeCard().offeredDeposit()).isEqualTo(50_000_000L);
            assertThat(detail.refunds()).hasSize(1);
        }

        @Test
        void 타인_계약은_존재를_숨기고_LEASE_NOT_FOUND() {
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 0, 11L, 1,
                    48_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 0L)));
            when(homeCards.findByIdForOwner(HOME, OTHER_USER)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.get(OTHER_USER, LEASE))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_NOT_FOUND);
        }

        @Test
        void 집_카드가_삭제돼도_계약은_보이고_deleted로_표시된다() {
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 0, 11L, 1,
                    48_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 0L)));
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(deletedHome));

            assertThat(service.get(USER, LEASE).homeCard().deleted()).isTrue();
        }

        @Test
        void 집_카드가_없으면_내_계약_목록은_빈_목록이고_DB를_조회하지_않는다() {
            when(homeCards.findAllByOwner(USER)).thenReturn(List.of());

            assertThat(service.listMine(USER)).isEmpty();
            verify(mapper, never()).findSummariesByHomeIds(any(), any());
        }

        @Test
        void 내_계약_목록은_종료일_오름차순으로_조회한다() {
            when(homeCards.findAllByOwner(USER)).thenReturn(List.of(home));
            when(mapper.findSummariesByHomeIds(any(), eq(SummarySort.END_DATE_ASC))).thenReturn(List.of(
                    new LeaseSummaryRow(LEASE, HOME, 0, 11L, 1, 48_000_000L, 0L,
                            LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 0L)));

            List<LeaseSummary> leases = service.listMine(USER);

            assertThat(leases).singleElement().extracting(LeaseSummary::leaseId).isEqualTo(LEASE);
        }
    }

    @Nested
    @DisplayName("수정·갱신·체크·삭제")
    class Write {

        @BeforeEach
        void ownedLease() {
            when(homeCards.findByIdForOwner(HOME, USER)).thenReturn(Optional.of(home));
        }

        @Test
        void PATCH는_revision이_다르면_409() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(2)));

            assertThatThrownBy(() -> service.updateCurrentTerms(USER, LEASE,
                    new LeasePatchRequest(1, 45_000_000L, null, null, null)))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_REVISION_CONFLICT);
        }

        @Test
        void PATCH는_바꿀_필드가_없으면_400() {
            assertThatThrownBy(() -> service.updateCurrentTerms(USER, LEASE,
                    new LeasePatchRequest(0, null, null, null, null)))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_VALIDATION);
        }

        @Test
        void PATCH로_보증금을_반환_합계보다_낮출_수_없다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(version(1, 48_000_000L)));
            when(mapper.sumRefunds(LEASE)).thenReturn(40_000_000L);

            assertThatThrownBy(() -> service.updateCurrentTerms(USER, LEASE,
                    new LeasePatchRequest(0, 30_000_000L, null, null, null)))
                    .isInstanceOfSatisfying(BusinessException.class, e -> {
                        assertThat(e.errorCode()).isEqualTo(ErrorCode.LEASE_VALIDATION);
                        assertThat(e.fields()).extracting("field").containsExactly("deposit");
                    });
            verify(mapper, never()).updateVersionTerms(any());
        }

        @Test
        void PATCH는_현재_이력을_고치고_revision을_올린다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            LeaseVersionRow current = version(1, 48_000_000L);
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(current));
            when(mapper.increaseRevision(eq(LEASE), eq(0), any())).thenReturn(1);
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 1, 11L, 1,
                    45_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 0L)));

            LeaseDetail detail = service.updateCurrentTerms(USER, LEASE, new LeasePatchRequest(0, 45_000_000L, null, null, null));

            assertThat(current.getDeposit()).isEqualTo(45_000_000L);
            verify(mapper).updateVersionTerms(current);
            assertThat(detail.revision()).isEqualTo(1);
        }

        @Test
        void 갱신은_다음_versionNo로_이력을_추가하고_대기_알림을_취소한다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findMaxVersionNo(LEASE)).thenReturn(1);
            when(mapper.findVersion(LEASE, 1)).thenReturn(Optional.of(version(1, 48_000_000L)));
            when(mapper.increaseRevision(eq(LEASE), eq(0), any())).thenReturn(1);
            givenInsertAssignsIds();

            LeaseVersionResult result = service.renew(USER, LEASE, new LeaseVersionCreateRequest(0, 50_000_000L, 0L,
                    LocalDate.of(2027, 1, 1), LocalDate.of(2028, 12, 31)));

            assertThat(result).isEqualTo(new LeaseVersionResult(LEASE, 11L, 2, 1));
            verify(mapper).cancelPendingReminders(eq(LEASE), any());
            verify(mapper).insertReminders(11L, List.of(
                    LocalDateTime.of(2028, 11, 1, 0, 0),
                    LocalDateTime.of(2028, 12, 1, 0, 0),
                    LocalDateTime.of(2028, 12, 24, 0, 0)), NOW);
        }

        @Test
        void PATCH로_종료일이_바뀌면_대기_알림을_다시_잡는다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(version(1, 48_000_000L)));
            when(mapper.increaseRevision(eq(LEASE), eq(0), any())).thenReturn(1);
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 1, 11L, 1,
                    48_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2027, 3, 31), 0L)));

            service.updateCurrentTerms(USER, LEASE, new LeasePatchRequest(0, null, null, null, LocalDate.of(2027, 3, 31)));

            verify(mapper).cancelPendingReminders(LEASE, NOW);
            verify(mapper).insertReminders(11L, List.of(
                    LocalDateTime.of(2027, 1, 30, 0, 0),
                    LocalDateTime.of(2027, 3, 1, 0, 0),
                    LocalDateTime.of(2027, 3, 24, 0, 0)), NOW);
        }

        @Test
        void PATCH로_종료일이_그대로면_알림을_건드리지_않는다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(version(1, 48_000_000L)));
            when(mapper.increaseRevision(eq(LEASE), eq(0), any())).thenReturn(1);
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 1, 11L, 1,
                    45_000_000L, 0L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 0L)));

            service.updateCurrentTerms(USER, LEASE, new LeasePatchRequest(0, 45_000_000L, null, null, null));

            verify(mapper, never()).cancelPendingReminders(anyLong(), any());
            verify(mapper, never()).insertReminders(anyLong(), any(), any());
        }

        @Test
        void 갱신_시작일이_직전_이력_종료일과_같거나_빠르면_400() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findMaxVersionNo(LEASE)).thenReturn(1);
            when(mapper.findVersion(LEASE, 1)).thenReturn(Optional.of(version(1, 48_000_000L))); // ~2026-12-31

            for (LocalDate start : List.of(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 13))) {
                assertThatThrownBy(() -> service.renew(USER, LEASE,
                        new LeaseVersionCreateRequest(0, 50_000_000L, 0L, start, LocalDate.of(2028, 12, 31))))
                        .isInstanceOfSatisfying(BusinessException.class, e -> {
                            assertThat(e.errorCode()).isEqualTo(ErrorCode.LEASE_VALIDATION);
                            assertThat(e.fields()).extracting("field").containsExactly("startDate");
                        });
            }
            verify(mapper, never()).insertVersion(any());
        }

        @Test
        void v2를_PATCH할_때_시작일이_직전_이력과_겹치면_400() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(1)));
            LeaseVersionRow current = new LeaseVersionRow(12L, LEASE, 2, 50_000_000L, 0L,
                    LocalDate.of(2027, 1, 1), LocalDate.of(2028, 12, 31), NOW, NOW);
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(current));
            when(mapper.findVersion(LEASE, 1)).thenReturn(Optional.of(version(1, 48_000_000L))); // ~2026-12-31

            assertThatThrownBy(() -> service.updateCurrentTerms(USER, LEASE,
                    new LeasePatchRequest(1, null, null, LocalDate.of(2026, 12, 13), null)))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.fields()).extracting("field").containsExactly("startDate"));
            verify(mapper, never()).updateVersionTerms(any());
        }

        @Test
        void v1을_PATCH할_때는_직전_이력이_없으므로_겹침을_확인하지_않는다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));
            when(mapper.findCurrentVersion(LEASE)).thenReturn(Optional.of(version(1, 48_000_000L)));
            when(mapper.increaseRevision(eq(LEASE), eq(0), any())).thenReturn(1);
            when(mapper.findSummary(LEASE)).thenReturn(Optional.of(new LeaseSummaryRow(LEASE, HOME, 1, 11L, 1,
                    48_000_000L, 0L, LocalDate.of(2024, 1, 1), LocalDate.of(2026, 12, 31), 0L)));

            service.updateCurrentTerms(USER, LEASE, new LeasePatchRequest(0, null, null, LocalDate.of(2024, 1, 1), null));

            verify(mapper, never()).findVersion(anyLong(), anyInt());
        }

        @Test
        void 입주_체크는_revision과_상관없이_덮어쓴다() {
            when(mapper.findActive(LEASE)).thenReturn(Optional.of(activeLease(5)));

            service.saveCheck(USER, LEASE, CheckType.FIXED_DATE, LocalDate.of(2025, 1, 2));

            verify(mapper).upsertCheck(eq(LEASE), eq(CheckType.FIXED_DATE), eq(LocalDate.of(2025, 1, 2)), any());
            verify(mapper, never()).increaseRevision(anyLong(), anyInt(), any());
        }

        @Test
        void 탈퇴하면_내_집_카드의_계약을_모두_지우고_대기_알림을_취소한다() {
            when(homeCards.findAllByOwner(USER)).thenReturn(List.of(home));

            service.deleteAllOfOwner(USER);

            verify(mapper).cancelPendingRemindersByHomeIds(List.of(HOME), NOW);
            verify(mapper).softDeleteByHomeIds(List.of(HOME), NOW);
        }

        @Test
        void 집_카드가_없는_사용자가_탈퇴하면_아무것도_하지_않는다() {
            when(homeCards.findAllByOwner(OTHER_USER)).thenReturn(List.of());

            service.deleteAllOfOwner(OTHER_USER);

            verify(mapper, never()).softDeleteByHomeIds(any(), any());
        }

        @Test
        void 삭제는_논리_삭제와_알림_취소를_함께_한다() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.of(activeLease(0)));

            service.delete(USER, LEASE);

            verify(mapper).softDelete(eq(LEASE), any());
            verify(mapper).cancelPendingReminders(eq(LEASE), any());
        }

        @Test
        void 이미_삭제된_계약은_LEASE_NOT_FOUND() {
            when(mapper.findActiveForUpdate(LEASE)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(USER, LEASE))
                    .extracting("errorCode").isEqualTo(ErrorCode.LEASE_NOT_FOUND);
        }
    }
}
