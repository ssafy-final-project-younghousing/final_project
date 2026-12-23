package com.youthhousing.consultation.persistence;

import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FailureCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * SQL은 resources/mapper/consultation/ConsultationMapper.xml.
 * <p>
 * 상태를 바꾸는 UPDATE는 모두 "지금 상태"를 WHERE 조건으로 건다. 조건이 안 맞으면 0행이 바뀌고,
 * 호출하는 쪽은 그 결과로 경쟁(중복 분석, 이미 끝난 분석)을 알아챈다 (consultation-erd.md "상담 상태 전이").
 * 분석 결과 저장·실패 표시는 ANALYZING으로 바꾼 시각(updated_at)까지 맞아야 반영된다. 재분석이 시작되면 이전 실행의 결과는 버려진다.
 */
@Mapper
public interface ConsultationMapper {

    // ── 상담 사건 ──
    void insertCase(ConsultationCaseRow row);

    Optional<ConsultationCaseRow> findCase(@Param("caseId") long caseId);

    /** 답변·재분석은 사건 행을 잠그고(FOR UPDATE) 처리해 같은 사건의 요청이 한 줄로 선다 */
    Optional<ConsultationCaseRow> findCaseForUpdate(@Param("caseId") long caseId);

    /** 답변 반영: revision이 expected일 때만 facts·status를 바꾸고 revision + 1 */
    int updateAnswer(@Param("caseId") long caseId, @Param("facts") String facts, @Param("status") ConsultationStatus status,
                     @Param("expectedRevision") int expectedRevision, @Param("now") LocalDateTime now);

    /** 분석 중이 아니고 revision이 일치할 때만 사용자 사실을 교체한다. */
    int updateFacts(@Param("caseId") long caseId, @Param("facts") String facts,
                    @Param("expectedRevision") int expectedRevision, @Param("now") LocalDateTime now);

    /**
     * 분석 다시 시작: COMPLETED·FAILED(재분석) 또는 남은 질문이 없는 NEEDS_INFO일 때 ANALYZING으로 바꾸고 실패 사유를 지운다.
     * NEEDS_INFO의 "남은 질문 없음"은 서비스가 사건 행 잠금 안에서 확인한다.
     */
    int startAnalysis(@Param("caseId") long caseId, @Param("now") LocalDateTime now);

    /** 분석 성공: ANALYZING이고 시작 시각이 같을 때만 COMPLETED */
    int completeAnalysis(@Param("caseId") long caseId, @Param("startedAt") LocalDateTime startedAt,
                         @Param("now") LocalDateTime now);

    /** 분석 실패: ANALYZING이고 시작 시각이 같을 때만 FAILED + 사유 */
    int failAnalysis(@Param("caseId") long caseId, @Param("startedAt") LocalDateTime startedAt,
                     @Param("failureCode") FailureCode failureCode, @Param("now") LocalDateTime now);

    /** before보다 먼저 ANALYZING이 된 사건을 FAILED(AI_TIMEOUT)로 바꾼다. 앱 재시작 등으로 멈춘 분석 정리용 */
    int failStaleAnalyses(@Param("before") LocalDateTime before, @Param("now") LocalDateTime now);

    /** 계약의 상담 목록, 최신순 */
    List<ConsultationSummaryRow> findSummariesByLease(@Param("leaseId") long leaseId);

    // ── 분석·인용 ──
    void insertAnalysis(AiAnalysisRow row);

    int insertCitation(@Param("analysisId") long analysisId, @Param("chunkId") long chunkId,
                       @Param("quotedText") String quotedText);

    Optional<AiAnalysisRow> findLatestAnalysis(@Param("caseId") long caseId);

    List<CitationRow> findCitations(@Param("analysisId") long analysisId);

    List<SourceChunkRow> searchSourceChunks(@Param("query") String query, @Param("focus") String focus, @Param("limit") int limit);

    /** 전문검색이 비었을 때의 대체 검색: 검색어가 제목·위치·본문에 글자 그대로 들어 있는 정도로 순위를 매긴다. keywords는 비어 있으면 안 된다. */
    List<SourceChunkRow> searchSourceChunksByKeywords(@Param("keywords") List<String> keywords,
                                                     @Param("focus") String focus, @Param("limit") int limit);

    // ── 근거 자료 ──
    List<SourceChunkRow> findSourceChunks(@Param("limit") int limit);
}
