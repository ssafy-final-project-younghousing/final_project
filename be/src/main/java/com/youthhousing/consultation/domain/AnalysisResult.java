package com.youthhousing.consultation.domain;

import java.util.List;
import java.util.Objects;

/**
 * 상담 결과 (OpenAPI AnalysisResult). ai_analysis.result JSON에 그대로 저장한다.
 * remaining·disclaimer는 AI가 아니라 서버가 넣는다.
 * 하위 레코드는 모델 출력 변환에도 쓰이므로 null 목록·null 원소를 빈 목록·제외로 정리한다.
 */
public record AnalysisResult(
        Judgement judgement,
        String summary,
        long remaining,
        List<FactKey> usedFactKeys,
        List<Condition> conditions,
        List<Procedure> procedures,
        List<PrecedentComparison> precedentComparisons,
        List<PendingCheck> pendingChecks,
        String disclaimer) {

    /** 고정 안내 문구 (법률 자문 아님) */
    public static final String DISCLAIMER = "이 결과는 법률 자문이 아니며, 실제 청구 가능 여부와 지급은 법원·기관의 판단에 따릅니다.";

    public AnalysisResult {
        usedFactKeys = clean(usedFactKeys);
        conditions = clean(conditions);
        procedures = clean(procedures);
        precedentComparisons = clean(precedentComparisons);
        pendingChecks = clean(pendingChecks);
    }

    /** 보호 조건과 충족 여부 */
    public record Condition(String description, ConditionStatus status, List<FactKey> factKeys, List<Long> citationIds) {
        public Condition {
            factKeys = clean(factKeys);
            citationIds = clean(citationIds);
        }
    }

    /** 회수 절차 한 단계 */
    public record Procedure(int order, String title, String description, List<String> documents, List<Long> citationIds) {
        public Procedure {
            documents = clean(documents);
            citationIds = clean(citationIds);
        }
    }

    /** 유사 판례와 사용자 상황의 차이 */
    public record PrecedentComparison(long citationId, String difference) {
    }

    /** 추가로 확인할 사항 */
    public record PendingCheck(String description, String evidenceDocument) {
    }

    /** null 목록은 빈 목록으로, null 원소는 빼고 불변 목록으로 */
    static <T> List<T> clean(List<T> values) {
        return values == null ? List.of() : values.stream().filter(Objects::nonNull).toList();
    }
}
