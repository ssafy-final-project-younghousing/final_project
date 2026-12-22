package com.youthhousing.lease.persistence;

import com.youthhousing.lease.domain.CheckType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL은 resources/mapper/lease/LeaseMapper.xml */
@Mapper
public interface LeaseMapper {

    enum SummarySort { START_DATE_DESC, END_DATE_ASC }

    // ── 쓰기 ──
    void insertLease(LeaseRow lease);

    void insertVersion(LeaseVersionRow version);

    int updateVersionTerms(LeaseVersionRow version);

    /** revision이 expected와 같을 때만 1 증가. 반영된 행 수를 돌려준다. */
    int increaseRevision(@Param("leaseId") long leaseId, @Param("expected") int expected, @Param("now") LocalDateTime now);

    int softDelete(@Param("leaseId") long leaseId, @Param("now") LocalDateTime now);

    int upsertCheck(@Param("leaseId") long leaseId, @Param("checkType") CheckType checkType,
                    @Param("confirmedDate") LocalDate confirmedDate, @Param("now") LocalDateTime now);

    int cancelPendingReminders(@Param("leaseId") long leaseId, @Param("now") LocalDateTime now);

    /** 알림 여러 건을 PENDING으로 등록한다 (OQ-07: 앱 안 알림) */
    int insertReminders(@Param("leaseVersionId") long leaseVersionId,
                        @Param("dueTimes") List<LocalDateTime> dueTimes, @Param("now") LocalDateTime now);

    /** 알림 시각이 지난 PENDING을 SENT(도착)로 바꾼다. 바꾼 건수를 돌려준다. */
    int markDueReminders(@Param("now") LocalDateTime now);

    /** 탈퇴: 집 카드들에 연결된 계약을 모두 논리 삭제한다 */
    int softDeleteByHomeIds(@Param("homeIds") Collection<Long> homeIds, @Param("now") LocalDateTime now);

    /** 탈퇴: 집 카드들에 연결된 계약의 대기 알림을 모두 취소한다 */
    int cancelPendingRemindersByHomeIds(@Param("homeIds") Collection<Long> homeIds, @Param("now") LocalDateTime now);

    // ── 읽기 ──
    /** 삭제되지 않은 계약 */
    Optional<LeaseRow> findActive(@Param("leaseId") long leaseId);

    /** 삭제되지 않은 계약을 행 잠금(SELECT … FOR UPDATE)으로 읽는다 */
    Optional<LeaseRow> findActiveForUpdate(@Param("leaseId") long leaseId);

    /** 멱등 키로 이전 등록을 찾는다 (삭제된 계약 포함) */
    Optional<LeaseRow> findByIdempotencyKey(@Param("homeId") long homeId, @Param("idempotencyKey") String idempotencyKey);

    /** 위와 같지만 잠금 읽기(FOR SHARE)로 다른 트랜잭션이 방금 커밋한 행까지 읽는다. 중복 키 경쟁 처리용. */
    Optional<LeaseRow> findByIdempotencyKeyLatest(@Param("homeId") long homeId, @Param("idempotencyKey") String idempotencyKey);

    Optional<LeaseVersionRow> findVersion(@Param("leaseId") long leaseId, @Param("versionNo") int versionNo);

    /** 위와 같지만 잠금 읽기(FOR SHARE). 중복 키 경쟁에서 이긴 쪽이 방금 커밋한 첫 이력을 읽을 때 쓴다. */
    Optional<LeaseVersionRow> findVersionLatest(@Param("leaseId") long leaseId, @Param("versionNo") int versionNo);

    Optional<LeaseVersionRow> findCurrentVersion(@Param("leaseId") long leaseId);

    int findMaxVersionNo(@Param("leaseId") long leaseId);

    Optional<LeaseSummaryRow> findSummary(@Param("leaseId") long leaseId);

    List<LeaseSummaryRow> findSummariesByHomeIds(@Param("homeIds") Collection<Long> homeIds, @Param("sort") SummarySort sort);

    List<LeaseVersionRow> findVersions(@Param("leaseId") long leaseId);

    List<MoveInCheckRow> findChecks(@Param("leaseId") long leaseId);

    List<RefundRow> findRefunds(@Param("leaseId") long leaseId);

    long sumRefunds(@Param("leaseId") long leaseId);

    /** 집 카드들의 활성 계약, 현재 이력에 걸린 PENDING·SENT 알림. 알림 시각 순 */
    List<ReminderRow> findRemindersByHomeIds(@Param("homeIds") Collection<Long> homeIds);

    /** 알림이 한 건도 없는 현재 이력 중 종료일이 아직 안 지난 것 (알림 기능 도입 전 계약 채우기용) */
    List<LeaseVersionRow> findCurrentVersionsWithoutReminders(@Param("today") LocalDate today);
}
