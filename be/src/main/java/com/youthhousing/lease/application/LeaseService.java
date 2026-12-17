package com.youthhousing.lease.application;

import com.youthhousing.common.api.ApiFieldError;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.lease.api.dto.HomeCardSummary;
import com.youthhousing.lease.api.dto.LeaseCreateRequest;
import com.youthhousing.lease.api.dto.LeaseDetail;
import com.youthhousing.lease.api.dto.LeasePatchRequest;
import com.youthhousing.lease.api.dto.LeaseSummary;
import com.youthhousing.lease.api.dto.LeaseTerms;
import com.youthhousing.lease.api.dto.LeaseVersionCreateRequest;
import com.youthhousing.lease.api.dto.LeaseVersionResult;
import com.youthhousing.lease.api.dto.MoveInCheckView;
import com.youthhousing.lease.api.dto.RefundItem;
import com.youthhousing.lease.domain.CheckType;
import com.youthhousing.lease.domain.ReminderSchedule;
import com.youthhousing.lease.persistence.LeaseMapper;
import com.youthhousing.lease.persistence.LeaseMapper.SummarySort;
import com.youthhousing.lease.persistence.LeaseRow;
import com.youthhousing.lease.persistence.LeaseSummaryRow;
import com.youthhousing.lease.persistence.LeaseVersionRow;
import com.youthhousing.lease.port.HomeCardQueryPort;
import com.youthhousing.lease.port.HomeCardRef;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Feature 3 계약 관리. 규칙 근거는 docs/.../feat3-lease-schedule/contracts/lease-erd.md와 결정 로그.
 * <ul>
 *   <li>소유권: lease.home_id → home_card.user_id = 로그인 사용자. 아니면 404 (DEC-41)</li>
 *   <li>동시 수정: 조건 변경(PATCH·갱신)은 계약 행을 잠그고 revision을 확인 (DEC-22)</li>
 *   <li>멱등: 계약 등록은 Idempotency-Key 선택 (DEC-43)</li>
 *   <li>만료 알림: 등록·갱신·종료일 수정 때 현재 이력 기준으로 60·30·7일 전 알림을 다시 잡는다 (OQ-07)</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class LeaseService {

    static final int MAX_IDEMPOTENCY_KEY_LENGTH = 80;

    private final LeaseMapper leaseMapper;
    private final HomeCardQueryPort homeCardQueryPort;
    private final Clock clock;

    public LeaseService(LeaseMapper leaseMapper, HomeCardQueryPort homeCardQueryPort, Clock clock) {
        this.leaseMapper = leaseMapper;
        this.homeCardQueryPort = homeCardQueryPort;
        this.clock = clock;
    }

    // ───────────────────────── 조회 ─────────────────────────

    /** GET /api/homes/{homeCardId}/leases — 시작일 내림차순 */
    public List<LeaseSummary> listByHomeCard(long userId, long homeCardId) {
        HomeCardRef home = homeCardQueryPort.findByIdForOwner(homeCardId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.HOME_CARD_NOT_FOUND));
        return leaseMapper.findSummariesByHomeIds(List.of(home.homeCardId()), SummarySort.START_DATE_DESC).stream()
                .map(row -> toSummary(row, home))
                .toList();
    }

    /** GET /api/leases — 집 카드가 삭제된 계약 포함, 종료일 오름차순 */
    public List<LeaseSummary> listMine(long userId) {
        Map<Long, HomeCardRef> homes = homeCardQueryPort.findAllByOwner(userId).stream()
                .collect(Collectors.toMap(HomeCardRef::homeCardId, Function.identity()));
        if (homes.isEmpty()) {
            return List.of();
        }
        return leaseMapper.findSummariesByHomeIds(homes.keySet(), SummarySort.END_DATE_ASC).stream()
                .map(row -> toSummary(row, homes.get(row.getHomeId())))
                .toList();
    }

    /** GET /api/leases/{leaseId} */
    public LeaseDetail get(long userId, long leaseId) {
        LeaseSummaryRow row = leaseMapper.findSummary(leaseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
        HomeCardRef home = requireOwner(row.getHomeId(), userId);
        LeaseSummary summary = toSummary(row, home);
        return new LeaseDetail(
                summary.leaseId(), summary.revision(), summary.homeCard(), summary.currentTerms(),
                summary.totalRefunded(), summary.remaining(),
                leaseMapper.findVersions(leaseId).stream().map(LeaseService::toTerms).toList(),
                leaseMapper.findChecks(leaseId).stream()
                        .map(c -> new MoveInCheckView(c.getCheckType(), c.getConfirmedDate())).toList(),
                leaseMapper.findRefunds(leaseId).stream()
                        .map(r -> new RefundItem(r.getRefundId(), r.getPaidOn(), r.getAmount())).toList());
    }

    // ───────────────────────── 등록 ─────────────────────────

    /**
     * POST /api/leases — 계약 + 첫 이력(versionNo=1)을 한 트랜잭션으로 저장한다 (DEC-21).
     * 같은 Idempotency-Key + 같은 본문이면 처음 결과를 그대로 돌려주고, 다른 본문이면 409.
     */
    @Transactional
    public LeaseVersionResult create(long userId, String idempotencyKey, LeaseCreateRequest request) {
        validateIdempotencyKey(idempotencyKey);
        validatePeriod(request.startDate(), request.endDate());
        HomeCardRef home = homeCardQueryPort.findByIdForOwner(request.homeCardId(), userId)
                .filter(card -> !card.deleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.HOME_CARD_NOT_FOUND));

        String requestHash = idempotencyKey == null ? null : hash(request);
        if (idempotencyKey != null) {
            var previous = leaseMapper.findByIdempotencyKey(home.homeCardId(), idempotencyKey);
            if (previous.isPresent()) {
                return replay(previous.get(), requestHash, false);
            }
        }

        LocalDateTime now = now();
        LeaseRow lease = new LeaseRow(null, home.homeCardId(), 0, idempotencyKey, requestHash, null, now, now);
        try {
            leaseMapper.insertLease(lease);
        } catch (DuplicateKeyException race) {
            // 같은 키의 동시 요청이 먼저 저장됨 → 그 결과를 재생하거나 409.
            // REPEATABLE READ에서 일반 SELECT는 앞선 스냅샷을 보므로, 계약 행과 첫 이력 모두 잠금 읽기로 읽는다.
            LeaseRow winner = leaseMapper.findByIdempotencyKeyLatest(home.homeCardId(), idempotencyKey)
                    .orElseThrow(() -> race);
            return replay(winner, requestHash, true);
        }
        LeaseVersionRow first = new LeaseVersionRow(null, lease.getLeaseId(), 1,
                request.deposit(), request.monthlyRent(), request.startDate(), request.endDate(), now, now);
        leaseMapper.insertVersion(first);
        scheduleReminders(first.getLeaseVersionId(), first.getEndDate(), now);
        return new LeaseVersionResult(lease.getLeaseId(), first.getLeaseVersionId(), 1, 0);
    }

    // ───────────────────────── 수정 ─────────────────────────

    /** PATCH /api/leases/{leaseId} — 현재 이력을 새 이력 없이 고친다 (오타 수정) */
    @Transactional
    public LeaseDetail updateCurrentTerms(long userId, long leaseId, LeasePatchRequest request) {
        if (!request.hasChanges()) {
            throw BusinessException.field(ErrorCode.LEASE_VALIDATION, "body", "바꿀 항목을 하나 이상 보내 주세요.");
        }
        LeaseRow lease = lockOwnedLease(userId, leaseId);
        checkRevision(lease, request.revision());

        LeaseVersionRow current = leaseMapper.findCurrentVersion(leaseId)
                .orElseThrow(() -> new IllegalStateException("lease without version: " + leaseId));
        LocalDate startDate = request.startDate() != null ? request.startDate() : current.getStartDate();
        LocalDate endDate = request.endDate() != null ? request.endDate() : current.getEndDate();
        long deposit = request.deposit() != null ? request.deposit() : current.getDeposit();
        validatePeriod(startDate, endDate);
        if (current.getVersionNo() > 1) {
            validateAfterPrevious(leaseId, current.getVersionNo() - 1, startDate);
        }
        validateDepositCoversRefunds(leaseId, deposit);

        boolean endDateChanged = !endDate.equals(current.getEndDate());
        LocalDateTime now = now();
        current.setDeposit(deposit);
        current.setMonthlyRent(request.monthlyRent() != null ? request.monthlyRent() : current.getMonthlyRent());
        current.setStartDate(startDate);
        current.setEndDate(endDate);
        current.setUpdatedAt(now);
        leaseMapper.updateVersionTerms(current);
        if (endDateChanged) {
            leaseMapper.cancelPendingReminders(leaseId, now);
            scheduleReminders(current.getLeaseVersionId(), endDate, now);
        }
        increaseRevision(leaseId, lease.getRevision());
        return get(userId, leaseId);
    }

    /** POST /api/leases/{leaseId}/versions — 갱신: 새 이력 + 대기 알림 취소 + 새 종료일 기준 알림 등록 (DEC-26, OQ-07) */
    @Transactional
    public LeaseVersionResult renew(long userId, long leaseId, LeaseVersionCreateRequest request) {
        LeaseRow lease = lockOwnedLease(userId, leaseId);
        checkRevision(lease, request.revision());
        validatePeriod(request.startDate(), request.endDate());
        int currentVersionNo = leaseMapper.findMaxVersionNo(leaseId);
        validateAfterPrevious(leaseId, currentVersionNo, request.startDate());
        validateDepositCoversRefunds(leaseId, request.deposit());

        LocalDateTime now = now();
        int versionNo = currentVersionNo + 1;
        LeaseVersionRow next = new LeaseVersionRow(null, leaseId, versionNo,
                request.deposit(), request.monthlyRent(), request.startDate(), request.endDate(), now, now);
        leaseMapper.insertVersion(next);
        leaseMapper.cancelPendingReminders(leaseId, now);
        scheduleReminders(next.getLeaseVersionId(), next.getEndDate(), now);
        increaseRevision(leaseId, lease.getRevision());
        return new LeaseVersionResult(leaseId, next.getLeaseVersionId(), versionNo, lease.getRevision() + 1);
    }

    /** PUT /api/leases/{leaseId}/checks/{checkType} — 항목 하나가 한 행, 덮어쓰기 (DEC-24) */
    @Transactional
    public MoveInCheckView saveCheck(long userId, long leaseId, CheckType checkType, LocalDate confirmedDate) {
        LeaseRow lease = leaseMapper.findActive(leaseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
        requireOwner(lease.getHomeId(), userId);
        leaseMapper.upsertCheck(leaseId, checkType, confirmedDate, now());
        return new MoveInCheckView(checkType, confirmedDate);
    }

    /** DELETE /api/leases/{leaseId} — 논리 삭제 + 대기 알림 취소 (DEC-23) */
    @Transactional
    public void delete(long userId, long leaseId) {
        lockOwnedLease(userId, leaseId);
        LocalDateTime now = now();
        leaseMapper.softDelete(leaseId, now);
        leaseMapper.cancelPendingReminders(leaseId, now);
    }

    /**
     * 회원 탈퇴 처리 (auth-erd.md "Feature 3·4의 탈퇴 이벤트 처리"): 사용자의 계약을 모두 논리 삭제하고 대기 알림을 취소한다.
     * 집 카드 물리 삭제 때 하위 기록을 지우는 일은 Feature 1 보존 정책이 정해지면 추가한다.
     */
    @Transactional
    public void deleteAllOfOwner(long userId) {
        List<Long> homeIds = homeCardQueryPort.findAllByOwner(userId).stream().map(HomeCardRef::homeCardId).toList();
        if (homeIds.isEmpty()) {
            return;
        }
        LocalDateTime now = now();
        leaseMapper.cancelPendingRemindersByHomeIds(homeIds, now);
        leaseMapper.softDeleteByHomeIds(homeIds, now);
    }

    // ───────────────────────── Feature 4 연동 ─────────────────────────

    /**
     * Feature 4 반환 기록·삭제용. 내 계약 행을 잠그고(FOR UPDATE) 현재 보증금을 돌려준다.
     * 반환 기록과 보증금 수정(PATCH·갱신)이 같은 행 잠금으로 줄을 서므로 "보증금 ≥ 반환 합계"가 깨지지 않는다 (OQ-09).
     * 호출하는 쪽 트랜잭션에 참여한다. 없거나 삭제됐거나 남의 계약이면 404 LEASE_NOT_FOUND.
     */
    @Transactional
    public long lockOwnedLeaseForRefund(long userId, long leaseId) {
        lockOwnedLease(userId, leaseId);
        return leaseMapper.findCurrentVersion(leaseId)
                .orElseThrow(() -> new IllegalStateException("lease without version: " + leaseId))
                .getDeposit();
    }

    /**
     * Feature 4 상담용. 내 계약의 현재 조건·반환 합계·입주 체크를 읽는다.
     * 없거나 삭제됐거나 남의 계약이면 404 LEASE_NOT_FOUND (상담 쪽에서 CONSULTATION_NOT_FOUND로 바꿀 수 있다).
     */
    public LeaseFactsForConsultation loadForConsultation(long userId, long leaseId) {
        LeaseSummaryRow row = leaseMapper.findSummary(leaseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
        requireOwner(row.getHomeId(), userId);
        return toConsultationFacts(row);
    }

    /**
     * Feature 4 비동기 분석용. 소유자 확인 없이 계약 값을 읽는다 (요청을 받을 때 이미 확인했다).
     * 분석 중 계약이 삭제됐으면 빈 값.
     */
    public Optional<LeaseFactsForConsultation> findForConsultation(long leaseId) {
        return leaseMapper.findSummary(leaseId).map(this::toConsultationFacts);
    }

    // ───────────────────────── 내부 ─────────────────────────

    private LeaseRow lockOwnedLease(long userId, long leaseId) {
        LeaseRow lease = leaseMapper.findActiveForUpdate(leaseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
        requireOwner(lease.getHomeId(), userId);
        return lease;
    }

    /** 타인 소유·없음은 존재 여부를 숨기고 LEASE_NOT_FOUND (IDOR 방어, DEC-41). 삭제된 집 카드도 소유자 확인에 쓴다 (DEC-48). */
    private HomeCardRef requireOwner(long homeId, long userId) {
        return homeCardQueryPort.findByIdForOwner(homeId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
    }

    private static void checkRevision(LeaseRow lease, int requested) {
        if (lease.getRevision() != requested) {
            throw new BusinessException(ErrorCode.LEASE_REVISION_CONFLICT);
        }
    }

    private void increaseRevision(long leaseId, int expected) {
        if (leaseMapper.increaseRevision(leaseId, expected, now()) != 1) {
            // 행 잠금을 잡고 있으므로 정상이라면 일어나지 않는다
            throw new BusinessException(ErrorCode.LEASE_REVISION_CONFLICT);
        }
    }

    private void validateDepositCoversRefunds(long leaseId, long deposit) {
        long refunded = leaseMapper.sumRefunds(leaseId);
        if (deposit < refunded) {
            throw BusinessException.field(ErrorCode.LEASE_VALIDATION, "deposit",
                    "보증금은 이미 받은 반환금 합계(" + refunded + "원)보다 작을 수 없습니다.");
        }
    }

    /**
     * 이력 기간은 겹치지 않는다 (DEC-51): v2 이상의 시작일은 직전 이력의 종료일보다 늦어야 한다.
     * 수정(PATCH)은 현재 이력만 고치므로 "다음 이력"은 없고, 직전 이력만 확인하면 된다.
     */
    private void validateAfterPrevious(long leaseId, int previousVersionNo, LocalDate startDate) {
        LeaseVersionRow previous = leaseMapper.findVersion(leaseId, previousVersionNo)
                .orElseThrow(() -> new IllegalStateException("missing version " + previousVersionNo + " of lease " + leaseId));
        if (!startDate.isAfter(previous.getEndDate())) {
            throw BusinessException.field(ErrorCode.LEASE_VALIDATION, "startDate",
                    "시작일은 직전 계약 종료일(" + previous.getEndDate() + ")보다 늦어야 합니다.");
        }
    }

    private static void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (!endDate.isAfter(startDate)) {
            throw BusinessException.field(ErrorCode.LEASE_VALIDATION, "endDate", "종료일은 시작일보다 늦어야 합니다.");
        }
    }

    private static void validateIdempotencyKey(String key) {
        if (key == null) {
            return;
        }
        List<ApiFieldError> errors = new ArrayList<>();
        if (key.isBlank()) {
            errors.add(new ApiFieldError("Idempotency-Key", "빈 값은 보낼 수 없습니다."));
        } else if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            errors.add(new ApiFieldError("Idempotency-Key", "최대 80자입니다."));
        }
        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.LEASE_VALIDATION, errors);
        }
    }

    /**
     * 처음 등록 결과 재생. 삭제된 계약의 키를 다시 쓰거나 본문이 다르면 409 (Feature 1·2와 같은 규칙).
     * afterRace: 중복 키 경쟁에서 진 경우. 이긴 쪽의 첫 이력은 이 트랜잭션 스냅샷 뒤에 커밋됐으므로 잠금 읽기로 읽는다.
     */
    private LeaseVersionResult replay(LeaseRow previous, String requestHash, boolean afterRace) {
        if (previous.getDeletedAt() != null || !previous.getRequestHash().equals(requestHash)) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
        LeaseVersionRow first = (afterRace
                ? leaseMapper.findVersionLatest(previous.getLeaseId(), 1)
                : leaseMapper.findVersion(previous.getLeaseId(), 1))
                .orElseThrow(() -> new IllegalStateException("lease without first version: " + previous.getLeaseId()));
        return new LeaseVersionResult(previous.getLeaseId(), first.getLeaseVersionId(), 1, 0);
    }

    /** 본문을 정해진 순서로 이어 붙여 해시한다. JSON 필드 순서·공백이 달라도 같은 요청은 같은 값이 된다. */
    static String hash(LeaseCreateRequest r) {
        String canonical = String.join("|", String.valueOf(r.homeCardId()), String.valueOf(r.deposit()),
                String.valueOf(r.monthlyRent()), String.valueOf(r.startDate()), String.valueOf(r.endDate()));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private LeaseFactsForConsultation toConsultationFacts(LeaseSummaryRow row) {
        LocalDate moveInReport = null;
        LocalDate fixed = null;
        for (var check : leaseMapper.findChecks(row.getLeaseId())) {
            switch (check.getCheckType()) {
                case MOVE_IN_REPORT -> moveInReport = check.getConfirmedDate();
                case FIXED_DATE -> fixed = check.getConfirmedDate();
            }
        }
        return new LeaseFactsForConsultation(row.getLeaseId(), row.getLeaseVersionId(), row.getDeposit(),
                row.getTotalRefunded(), row.getStartDate(), row.getEndDate(), moveInReport, fixed);
    }

    private void scheduleReminders(long leaseVersionId, LocalDate endDate, LocalDateTime now) {
        List<LocalDateTime> dueTimes = ReminderSchedule.dueTimes(endDate, now);
        if (!dueTimes.isEmpty()) {
            leaseMapper.insertReminders(leaseVersionId, dueTimes, now);
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static LeaseSummary toSummary(LeaseSummaryRow row, HomeCardRef home) {
        LeaseTerms terms = new LeaseTerms(row.getLeaseVersionId(), row.getVersionNo(), row.getDeposit(),
                row.getMonthlyRent(), row.getStartDate(), row.getEndDate());
        long refunded = row.getTotalRefunded();
        return new LeaseSummary(row.getLeaseId(), row.getRevision(), HomeCardSummary.from(home), terms,
                refunded, row.getDeposit() - refunded);
    }

    private static LeaseTerms toTerms(LeaseVersionRow v) {
        return new LeaseTerms(v.getLeaseVersionId(), v.getVersionNo(), v.getDeposit(), v.getMonthlyRent(),
                v.getStartDate(), v.getEndDate());
    }
}
