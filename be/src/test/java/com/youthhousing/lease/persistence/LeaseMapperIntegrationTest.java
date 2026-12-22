package com.youthhousing.lease.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.MySqlTestcontainersConfiguration;
import com.youthhousing.lease.domain.CheckType;
import com.youthhousing.lease.persistence.LeaseMapper.SummarySort;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 MySQL 8.4(Testcontainers)에 Flyway 마이그레이션(V100, V200)을 적용하고 SQL을 검증한다.
 * Docker Desktop이 실행 중이어야 한다. 각 테스트는 끝나면 롤백된다.
 */
@SpringBootTest
@Import(MySqlTestcontainersConfiguration.class)
@Transactional
class LeaseMapperIntegrationTest {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 13, 3, 0);

    @Autowired
    LeaseMapper mapper;

    @Autowired
    JdbcTemplate jdbc;

    long insertLease(long homeId, LocalDate start, LocalDate end, long deposit) {
        LeaseRow lease = new LeaseRow(null, homeId, 0, null, null, null, NOW, NOW);
        mapper.insertLease(lease);
        mapper.insertVersion(new LeaseVersionRow(null, lease.getLeaseId(), 1, deposit, 0L, start, end, NOW, NOW));
        return lease.getLeaseId();
    }

    void insertRefund(long leaseId, long amount, String key) {
        jdbc.update("INSERT INTO refund (lease_id, amount, paid_on, request_key, created_at) VALUES (?, ?, ?, ?, ?)",
                leaseId, amount, LocalDate.of(2026, 12, 20), key, NOW);
    }

    @Test
    void 요약은_가장_큰_versionNo와_반환_합계를_함께_읽는다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), 48_000_000L);
        mapper.insertVersion(new LeaseVersionRow(null, leaseId, 2, 50_000_000L, 0L,
                LocalDate.of(2027, 1, 1), LocalDate.of(2028, 12, 31), NOW, NOW));
        insertRefund(leaseId, 30_000_000L, "k1");
        insertRefund(leaseId, 10_000_000L, "k2");

        LeaseSummaryRow summary = mapper.findSummary(leaseId).orElseThrow();

        assertThat(summary.getVersionNo()).isEqualTo(2);
        assertThat(summary.getDeposit()).isEqualTo(50_000_000L);
        assertThat(summary.getTotalRefunded()).isEqualTo(40_000_000L);
    }

    @Test
    void 목록_정렬은_요청한_기준을_따른다() {
        long early = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 1L);
        long late = insertLease(1L, LocalDate.of(2025, 6, 1), LocalDate.of(2027, 1, 1), 1L);

        assertThat(mapper.findSummariesByHomeIds(List.of(1L), SummarySort.END_DATE_ASC))
                .extracting(LeaseSummaryRow::getLeaseId).containsExactly(early, late);
        assertThat(mapper.findSummariesByHomeIds(List.of(1L), SummarySort.START_DATE_DESC))
                .extracting(LeaseSummaryRow::getLeaseId).containsExactly(late, early);
    }

    @Test
    void 삭제된_계약은_조회에서_빠진다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 1L);

        assertThat(mapper.softDelete(leaseId, NOW)).isEqualTo(1);

        assertThat(mapper.findSummary(leaseId)).isEmpty();
        assertThat(mapper.findActiveForUpdate(leaseId)).isEmpty();
        assertThat(mapper.softDelete(leaseId, NOW)).isZero();
    }

    @Test
    void 같은_항목의_입주_체크는_한_행으로_덮어쓴다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 1L);

        mapper.upsertCheck(leaseId, CheckType.FIXED_DATE, LocalDate.of(2025, 1, 2), NOW);
        mapper.upsertCheck(leaseId, CheckType.FIXED_DATE, LocalDate.of(2025, 1, 5), NOW);

        assertThat(mapper.findChecks(leaseId)).singleElement()
                .extracting(MoveInCheckRow::getConfirmedDate).isEqualTo(LocalDate.of(2025, 1, 5));
    }

    @Test
    void revision은_기대값이_맞을_때만_오른다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 1L);

        assertThat(mapper.increaseRevision(leaseId, 5, NOW)).isZero();
        assertThat(mapper.increaseRevision(leaseId, 0, NOW)).isEqualTo(1);
        assertThat(mapper.findActive(leaseId).orElseThrow().getRevision()).isEqualTo(1);
    }

    @Test
    void 대기_알림만_취소한다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), 1L);
        long versionId = mapper.findCurrentVersion(leaseId).orElseThrow().getLeaseVersionId();
        jdbc.update("INSERT INTO reminder (lease_version_id, due_at, status, created_at, updated_at) VALUES (?, ?, 'PENDING', ?, ?)",
                versionId, NOW, NOW, NOW);
        jdbc.update("INSERT INTO reminder (lease_version_id, due_at, status, created_at, updated_at) VALUES (?, ?, 'SENT', ?, ?)",
                versionId, NOW, NOW, NOW);

        assertThat(mapper.cancelPendingReminders(leaseId, NOW)).isEqualTo(1);
    }

    @Test
    void 알림은_현재_이력_것만_시각_순으로_읽고_시각이_지나면_도착으로_바뀐다() {
        long leaseId = insertLease(1L, LocalDate.of(2025, 1, 1), LocalDate.of(2027, 1, 1), 1L);
        long v1 = mapper.findCurrentVersion(leaseId).orElseThrow().getLeaseVersionId();
        mapper.insertReminders(v1, List.of(NOW.minusDays(1), NOW.plusDays(10)), NOW);
        assertThat(mapper.findRemindersByHomeIds(List.of(1L)))
                .filteredOn(r -> r.getLeaseId() == leaseId)
                .extracting("dueAt", "status")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(NOW.minusDays(1), "PENDING"),
                        org.assertj.core.groups.Tuple.tuple(NOW.plusDays(10), "PENDING"));

        assertThat(mapper.markDueReminders(NOW)).isGreaterThanOrEqualTo(1);
        assertThat(mapper.findRemindersByHomeIds(List.of(1L)))
                .filteredOn(r -> r.getLeaseId() == leaseId)
                .extracting("status").containsExactly("SENT", "PENDING");

        // 갱신(v2)하면 v1 알림은 목록에서 빠진다
        LeaseVersionRow v2 = new LeaseVersionRow(null, leaseId, 2, 1L, 0L,
                LocalDate.of(2027, 1, 2), LocalDate.of(2029, 1, 1), NOW, NOW);
        mapper.insertVersion(v2);
        assertThat(mapper.findRemindersByHomeIds(List.of(1L))).noneMatch(r -> r.getLeaseId() == leaseId);
        assertThat(mapper.findCurrentVersionsWithoutReminders(LocalDate.of(2026, 12, 13)))
                .extracting("leaseVersionId").contains(v2.getLeaseVersionId()).doesNotContain(v1);
    }

    @Test
    void 탈퇴_정리는_집_카드들의_계약을_지우고_대기_알림만_취소한다() {
        long leaseId = insertLease(2L, LocalDate.of(2025, 1, 1), LocalDate.of(2027, 1, 1), 1L);
        long versionId = mapper.findCurrentVersion(leaseId).orElseThrow().getLeaseVersionId();
        mapper.insertReminders(versionId, List.of(NOW.plusDays(10)), NOW);

        assertThat(mapper.cancelPendingRemindersByHomeIds(List.of(2L), NOW)).isGreaterThanOrEqualTo(1);
        assertThat(mapper.softDeleteByHomeIds(List.of(2L), NOW)).isGreaterThanOrEqualTo(1);

        assertThat(mapper.findActive(leaseId)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT status FROM reminder WHERE lease_version_id = ?", String.class, versionId))
                .isEqualTo("CANCELED");
    }

    @Test
    void 같은_집_카드에_같은_멱등_키는_두_번_저장할_수_없다() {
        mapper.insertLease(new LeaseRow(null, 1L, 0, "key-1", "h", null, NOW, NOW));

        assertThatThrownBy(() -> mapper.insertLease(new LeaseRow(null, 1L, 0, "key-1", "h", null, NOW, NOW)))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(mapper.findByIdempotencyKeyLatest(1L, "key-1")).isPresent();
    }

    @Test
    void DB도_종료일이_시작일보다_늦어야_한다() {
        LeaseRow lease = new LeaseRow(null, 1L, 0, null, null, null, NOW, NOW);
        mapper.insertLease(lease);

        assertThatThrownBy(() -> mapper.insertVersion(new LeaseVersionRow(null, lease.getLeaseId(), 1, 1L, 0L,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 1), NOW, NOW)))
                // MySQL 8.4의 CHECK(3819/HY000)는 번역기 버전에 따라 UncategorizedSQLException이 된다.
                .isInstanceOf(DataAccessException.class)
                .rootCause()
                .isInstanceOf(SQLException.class)
                .satisfies(cause -> {
                    SQLException sql = (SQLException) cause;
                    assertThat(sql.getErrorCode()).isEqualTo(3819);
                    assertThat(sql.getSQLState()).isEqualTo("HY000");
                    assertThat(sql.getMessage()).contains("ck_lease_version_period");
                });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lease_version WHERE lease_id = ?",
                Long.class, lease.getLeaseId())).isZero();
    }
}
