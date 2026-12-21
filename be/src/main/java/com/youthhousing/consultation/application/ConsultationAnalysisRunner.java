package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.CitationVerifier;
import com.youthhousing.consultation.domain.CitationVerifier.VerifiedAnalysis;
import com.youthhousing.consultation.domain.LegalAssessment;
import com.youthhousing.consultation.domain.ResultGuard;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FactSheet;
import com.youthhousing.consultation.domain.FailureCode;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.persistence.AiAnalysisRow;
import com.youthhousing.consultation.persistence.ConsultationCaseRow;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.lease.application.LeaseFactsForConsultation;
import com.youthhousing.lease.application.LeaseService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 분석 한 건 실행 (백그라운드 스레드). 순서:
 * <ol>
 *   <li>사건이 아직 이 요청의 ANALYZING인지 확인 (재분석·시간 초과로 바뀌었으면 그만둔다)</li>
 *   <li>계약 값을 다시 읽어 입력 스냅샷을 만든다</li>
 *   <li>근거 검색 → 분석기 호출 → 인용 검증. 이 구간은 DB 트랜잭션 밖이다 (모델 호출이 수십 초 걸려도 커넥션을 잡지 않는다)</li>
 *   <li>결과·인용 저장과 COMPLETED를 한 트랜잭션으로 (DEC-30). 실패하면 FAILED + 사유</li>
 * </ol>
 */
@Component
public class ConsultationAnalysisRunner {

    private static final Logger log = LoggerFactory.getLogger(ConsultationAnalysisRunner.class);

    private final ConsultationMapper mapper;
    private final LeaseService leaseService;
    private final SourceRetriever retriever;
    private final ConsultationAnalyzer analyzer;
    private final ConsultationJson json;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public ConsultationAnalysisRunner(ConsultationMapper mapper, LeaseService leaseService, SourceRetriever retriever,
                                      ConsultationAnalyzer analyzer, ConsultationJson json,
                                      TransactionTemplate transaction, Clock clock) {
        this.mapper = mapper;
        this.leaseService = leaseService;
        this.retriever = retriever;
        this.analyzer = analyzer;
        this.json = json;
        this.transaction = transaction;
        this.clock = clock;
    }

    public void run(AnalysisRequested request) {
        try {
            Optional<ConsultationCaseRow> found = mapper.findCase(request.caseId());
            if (found.isEmpty() || !isCurrent(found.get(), request)) {
                log.info("analysis skipped, case {} is no longer analyzing for this request", request.caseId());
                return;
            }
            ConsultationCaseRow row = found.get();
            Optional<LeaseFactsForConsultation> lease = leaseService.findForConsultation(row.getLeaseId());
            if (lease.isEmpty()) {
                fail(request, FailureCode.AI_UNAVAILABLE);  // 분석 중 계약이 삭제됨. 상담 조회는 어차피 404
                return;
            }
            FactSheet sheet = new FactSheet(LeaseFactsMapping.toAutoFacts(lease.get()), json.readFacts(row.getFacts()));
            AnalysisInput input = new AnalysisInput(row.getCaseId(), row.getRevision(), lease.get().leaseVersionId(),
                    lease.get().deposit(), lease.get().remaining(), sheet.entries());

            List<SourceChunk> sources = retriever.retrieve(input);
            AnalyzerOutput output = analyzer.analyze(input, sources);
            // 인용 검증 → 사실·서버 판단 보조에 맞게 보정 (낙관적인 판단·모순된 조건 차단)
            Optional<VerifiedAnalysis> verified = CitationVerifier.verify(output, sources, input.remaining())
                    .map(v -> new VerifiedAnalysis(
                            ResultGuard.apply(v.result(), input, LegalAssessment.of(input)), v.citations()));
            if (verified.isEmpty()) {
                log.warn("analysis of case {} has no citation matching the sources", request.caseId());
                fail(request, FailureCode.CITATION_UNVERIFIED);
                return;
            }
            complete(request, input, verified.get());
        } catch (RuntimeException e) {
            log.warn("analysis of case {} failed", request.caseId(), e);
            fail(request, FailureCode.AI_UNAVAILABLE);
        }
    }

    /** 이 요청이 시작한 ANALYZING일 때만 FAILED로 바꾼다. 실패 표시 자체가 실패하면 시간 초과 정리가 처리한다 */
    public void fail(AnalysisRequested request, FailureCode code) {
        try {
            mapper.failAnalysis(request.caseId(), request.startedAt(), code, now());
        } catch (RuntimeException e) {
            log.error("could not mark case {} as failed ({})", request.caseId(), code, e);
        }
    }

    private void complete(AnalysisRequested request, AnalysisInput input, VerifiedAnalysis verified) {
        transaction.executeWithoutResult(status -> {
            LocalDateTime now = now();
            // 상태부터 바꾼다: 행이 잠기고, 그사이 재분석·시간 초과가 있었으면 0행이라 아무것도 저장하지 않는다
            if (mapper.completeAnalysis(request.caseId(), request.startedAt(), now) != 1) {
                log.info("analysis result of case {} discarded, a newer request took over", request.caseId());
                return;
            }
            AiAnalysisRow analysis = new AiAnalysisRow(null, input.caseId(), input.leaseVersionId(), input.caseRevision(),
                    json.write(input), json.write(verified.result()), analyzer.modelVersion(), now);
            mapper.insertAnalysis(analysis);
            for (var citation : verified.citations()) {
                mapper.insertCitation(analysis.getAnalysisId(), citation.chunkId(), citation.quotedText());
            }
        });
    }

    private static boolean isCurrent(ConsultationCaseRow row, AnalysisRequested request) {
        return row.getStatus() == ConsultationStatus.ANALYZING && request.startedAt().equals(row.getUpdatedAt());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
