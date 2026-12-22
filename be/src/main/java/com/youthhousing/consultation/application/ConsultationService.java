package com.youthhousing.consultation.application;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.consultation.api.dto.AnalysisView;
import com.youthhousing.consultation.api.dto.CitationView;
import com.youthhousing.consultation.api.dto.ConsultationAnswerRequest;
import com.youthhousing.consultation.api.dto.ConsultationFactsRequest;
import com.youthhousing.consultation.api.dto.ConsultationStartRequest;
import com.youthhousing.consultation.api.dto.ConsultationSummary;
import com.youthhousing.consultation.api.dto.ConsultationView;
import com.youthhousing.consultation.api.dto.FailureView;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.DepositInsurance;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactSheet;
import com.youthhousing.consultation.domain.Question;
import com.youthhousing.consultation.domain.QuestionPlanner;
import com.youthhousing.consultation.domain.SeniorRights;
import com.youthhousing.consultation.domain.UserFacts;
import com.youthhousing.consultation.persistence.ConsultationCaseRow;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.lease.application.LeaseFactsForConsultation;
import com.youthhousing.lease.application.LeaseService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Feature 4 상담 (B-08 시작, B-09 질문, B-10 결과). 규칙 근거는 consultation-erd.md와 feat3-feat4.yaml Consultations 태그.
 * <ul>
 *   <li>질문은 동기: 서버 규칙({@link QuestionPlanner})이 빠진 사실을 하나씩 묻는다 (DEC-34, DEC-47)</li>
 *   <li>분석은 비동기: ANALYZING으로 바꾼 트랜잭션이 커밋되면 {@link AnalysisRequested} 이벤트로 시작하고, fe는 GET으로 폴링한다</li>
 *   <li>사용자 사실만 저장하고 계약 값은 매번 다시 읽는다. 분석 때만 input_snapshot에 고정한다 (DEC-33)</li>
 *   <li>소유권은 상담 → 계약 → 집 카드 → 사용자로 확인한다. 남의 상담·삭제된 계약의 상담은 404 (DEC-41)</li>
 * </ul>
 */
@Service
@Transactional
public class ConsultationService {

    /** "오늘"은 사용자 기준인 한국 날짜다. DB·Clock은 UTC */
    static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");

    private final ConsultationMapper mapper;
    private final LeaseService leaseService;
    private final ConsultationJson json;
    private final AnalysisRateLimiter rateLimiter;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ConsultationService(ConsultationMapper mapper, LeaseService leaseService, ConsultationJson json,
                               AnalysisRateLimiter rateLimiter, ApplicationEventPublisher events, Clock clock) {
        this.mapper = mapper;
        this.leaseService = leaseService;
        this.json = json;
        this.rateLimiter = rateLimiter;
        this.events = events;
        this.clock = clock;
    }

    /** GET /api/leases/{leaseId}/consultations — 최신순 */
    @Transactional(readOnly = true)
    public List<ConsultationSummary> list(long userId, long leaseId) {
        leaseService.loadForConsultation(userId, leaseId);  // 소유자 확인 (404 LEASE_NOT_FOUND)
        return mapper.findSummariesByLease(leaseId).stream().map(ConsultationSummary::from).toList();
    }

    /** POST /api/leases/{leaseId}/consultations — 빠진 사실이 있으면 첫 질문, 없으면 분석 시작 */
    public ConsultationView start(long userId, long leaseId, ConsultationStartRequest request) {
        LeaseFactsForConsultation lease = leaseService.loadForConsultation(userId, leaseId);

        UserFacts facts = UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known(request.moveOutDate().toString()));
        if (request.seniorRights() != null) {
            facts = facts.with(FactKey.SENIOR_RIGHTS, request.seniorRights() == SeniorRights.UNKNOWN
                    ? FactAnswer.unknown() : FactAnswer.known(request.seniorRights().name()));
        }
        if (request.depositInsurance() != null) {
            facts = facts.with(FactKey.DEPOSIT_INSURANCE, request.depositInsurance() == DepositInsurance.UNKNOWN
                    ? FactAnswer.unknown() : FactAnswer.known(request.depositInsurance().name()));
        }

        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), facts);
        List<Question> pending = QuestionPlanner.pending(sheet);
        ConsultationStatus status = pending.isEmpty() ? ConsultationStatus.ANALYZING : ConsultationStatus.NEEDS_INFO;
        if (status == ConsultationStatus.ANALYZING) {
            rateLimiter.acquire(userId);
        }

        LocalDateTime now = now();
        ConsultationCaseRow row = new ConsultationCaseRow(null, leaseId, status, 0, json.writeFacts(facts), null, now, now);
        mapper.insertCase(row);
        if (status == ConsultationStatus.ANALYZING) {
            events.publishEvent(new AnalysisRequested(row.getCaseId(), now));
        }
        return view(row, sheet, pending);
    }

    /** POST /api/consultations/{caseId}/answers — 지금 질문에 답한다. 마지막 답이면 분석 시작 */
    public ConsultationView answer(long userId, long caseId, ConsultationAnswerRequest request) {
        ConsultationCaseRow row = mapper.findCaseForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        LeaseFactsForConsultation lease = loadOwnedLease(userId, row);
        if (row.getStatus() != ConsultationStatus.NEEDS_INFO) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }

        UserFacts facts = json.readFacts(row.getFacts());
        List<Question> pending = QuestionPlanner.pending(new FactSheet(LeaseFactsMapping.toAutoFacts(lease), facts));
        if (pending.isEmpty() || pending.getFirst().questionId() != request.questionId()) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);  // 지금 묻고 있지 않은 질문
        }
        Question current = pending.getFirst();
        FactAnswer answer = current.toAnswer(request.value(), request.unknown(), today());

        UserFacts updated = facts.with(current.questionId(), answer);
        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), updated);
        List<Question> next = QuestionPlanner.pending(sheet);
        ConsultationStatus status = next.isEmpty() ? ConsultationStatus.ANALYZING : ConsultationStatus.NEEDS_INFO;
        if (status == ConsultationStatus.ANALYZING) {
            rateLimiter.acquire(userId);
        }

        LocalDateTime now = now();
        String factsJson = json.writeFacts(updated);
        if (mapper.updateAnswer(caseId, factsJson, status, row.getRevision(), now) != 1) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);  // 행 잠금 중이라 정상이면 일어나지 않는다
        }
        row.setFacts(factsJson);
        row.setStatus(status);
        row.setRevision(row.getRevision() + 1);
        row.setUpdatedAt(now);
        if (status == ConsultationStatus.ANALYZING) {
            events.publishEvent(new AnalysisRequested(caseId, now));
        }
        return view(row, sheet, next);
    }

    /** GET /api/consultations/{caseId} — ANALYZING 동안 fe가 2초 간격으로 폴링한다 */
    @Transactional(readOnly = true)
    public ConsultationView get(long userId, long caseId) {
        ConsultationCaseRow row = mapper.findCase(caseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        LeaseFactsForConsultation lease = loadOwnedLease(userId, row);
        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), json.readFacts(row.getFacts()));
        List<Question> pending = row.getStatus() == ConsultationStatus.NEEDS_INFO ? QuestionPlanner.pending(sheet) : List.of();
        return view(row, sheet, pending);
    }

    /**
     * POST /api/consultations/{caseId}/analyses — 최신 계약 값과 현재 사실로 다시 분석한다. 이전 분석은 지우지 않는다.
     * COMPLETED·FAILED일 때, 그리고 질문이 더 남지 않은 NEEDS_INFO일 때(상담 중 입주 체크가 채워진 경우) 할 수 있다.
     */
    public ConsultationView reanalyze(long userId, long caseId) {
        ConsultationCaseRow row = mapper.findCaseForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        LeaseFactsForConsultation lease = loadOwnedLease(userId, row);
        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), json.readFacts(row.getFacts()));
        boolean allowed = row.getStatus().canReanalyze()
                || (row.getStatus() == ConsultationStatus.NEEDS_INFO && QuestionPlanner.pending(sheet).isEmpty());
        if (!allowed) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }
        rateLimiter.acquire(userId);

        LocalDateTime now = now();
        if (mapper.startAnalysis(caseId, now) != 1) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }
        row.setStatus(ConsultationStatus.ANALYZING);
        row.setFailureCode(null);
        row.setUpdatedAt(now);
        events.publishEvent(new AnalysisRequested(caseId, now));
        return view(row, sheet, List.of());
    }

    /** 후속 질문용 사실 스냅샷. AI 호출 동안 DB 트랜잭션을 유지하지 않는다. */
    @Transactional(readOnly = true)
    public AnalysisInput followupInput(long userId, long caseId) {
        ConsultationCaseRow row = mapper.findCase(caseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        LeaseFactsForConsultation lease = loadOwnedLease(userId, row);
        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), json.readFacts(row.getFacts()));
        return new AnalysisInput(caseId, row.getRevision(), lease.leaseVersionId(), lease.deposit(), lease.remaining(), sheet.entries());
    }

    /** 저장된 사용자 사실 수정. 이전 분석은 이력이며 새 revision의 현재 결과가 아니다. */
    public ConsultationView updateFacts(long userId, long caseId, ConsultationFactsRequest request) {
        ConsultationCaseRow row = mapper.findCaseForUpdate(caseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND));
        LeaseFactsForConsultation lease = loadOwnedLease(userId, row);
        if (row.getStatus() == ConsultationStatus.ANALYZING || row.getRevision() != request.revision().intValue()) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }
        UserFacts facts = UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known(request.moveOutDate().toString()));
        var buildingStatus = json.readFacts(row.getFacts()).get(FactKey.BUILDING_STATUS);
        if (buildingStatus.isPresent()) {
            facts = facts.with(FactKey.BUILDING_STATUS, buildingStatus.get());
        }
        if (request.seniorRights() != null) {
            facts = facts.with(FactKey.SENIOR_RIGHTS, request.seniorRights() == SeniorRights.UNKNOWN
                    ? FactAnswer.unknown() : FactAnswer.known(request.seniorRights().name()));
        }
        if (request.depositInsurance() != null) {
            facts = facts.with(FactKey.DEPOSIT_INSURANCE, request.depositInsurance() == DepositInsurance.UNKNOWN
                    ? FactAnswer.unknown() : FactAnswer.known(request.depositInsurance().name()));
        }
        LocalDateTime now = now();
        if (mapper.updateFacts(caseId, json.writeFacts(facts), request.revision(), now) != 1) {
            throw new BusinessException(ErrorCode.CONSULTATION_STATE_CONFLICT);
        }
        row.setRevision(row.getRevision() + 1);
        row.setStatus(ConsultationStatus.NEEDS_INFO);
        row.setFailureCode(null);
        row.setUpdatedAt(now);
        FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease), facts);
        return view(row, sheet, QuestionPlanner.pending(sheet));
    }

    // ───────────────────────── 내부 ─────────────────────────

    /** 상담의 계약이 내 것인지 확인. 계약이 없거나 삭제됐거나 남의 것이면 상담 자체를 숨긴다 (404 CONSULTATION_NOT_FOUND) */
    private LeaseFactsForConsultation loadOwnedLease(long userId, ConsultationCaseRow row) {
        try {
            return leaseService.loadForConsultation(userId, row.getLeaseId());
        } catch (BusinessException e) {
            if (e.errorCode() == ErrorCode.LEASE_NOT_FOUND) {
                throw new BusinessException(ErrorCode.CONSULTATION_NOT_FOUND);
            }
            throw e;
        }
    }

    private ConsultationView view(ConsultationCaseRow row, FactSheet sheet, List<Question> pending) {
        boolean asking = row.getStatus() == ConsultationStatus.NEEDS_INFO;
        AnalysisView analysis = mapper.findLatestAnalysis(row.getCaseId())
                .map(a -> new AnalysisView(a.getAnalysisId(), a.getCaseRevision(), a.getLeaseVersionId(),
                        a.getModelVersion(), a.getCreatedAt().toInstant(ZoneOffset.UTC), json.readResult(a.getResult()),
                        mapper.findCitations(a.getAnalysisId()).stream().map(CitationView::from).toList()))
                .orElse(null);
        FailureView failure = row.getStatus() == ConsultationStatus.FAILED && row.getFailureCode() != null
                ? FailureView.of(row.getFailureCode()) : null;
        return new ConsultationView(row.getCaseId(), row.getLeaseId(), row.getStatus(), row.getRevision(),
                sheet.entries(),
                asking && !pending.isEmpty() ? pending.getFirst() : null,
                asking ? pending.size() : 0,
                analysis, failure,
                row.getCreatedAt().toInstant(ZoneOffset.UTC), row.getUpdatedAt().toInstant(ZoneOffset.UTC));
    }

    /** DATETIME(6)에 그대로 저장되도록 마이크로초로 자른다. 분석 결과를 저장할 때 이 값으로 비교한다 */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(SERVICE_ZONE));
    }
}
