package com.youthhousing.consultation.domain;

import java.util.List;

/**
 * 분석기(AI 또는 규칙)가 내놓는 초안. 서버는 이것을 그대로 믿지 않는다:
 * {@link CitationVerifier}가 인용을 원문과 대조하고, remaining·disclaimer를 직접 채워 {@link AnalysisResult}로 만든다.
 * AI가 빈 값(null)을 낼 수 있으므로 모든 목록은 null을 허용한다.
 */
public record AnalyzerOutput(
        Judgement judgement,
        String summary,
        List<FactKey> usedFactKeys,
        List<AnalysisResult.Condition> conditions,
        List<AnalysisResult.Procedure> procedures,
        List<AnalysisResult.PrecedentComparison> precedentComparisons,
        List<AnalysisResult.PendingCheck> pendingChecks,
        List<CitationDraft> citations) {

    /** 인용 초안: 어느 원문(chunkId)의 어느 구절(quotedText)을 근거로 삼았는지 */
    public record CitationDraft(long chunkId, String quotedText) {
    }
}
