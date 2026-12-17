package com.youthhousing.consultation.domain;

import java.util.List;

/**
 * 분석 입력. 분석 시작 시점의 계약 값·미반환액·사실 전체이며, ai_analysis.input_snapshot에 그대로 저장한다 (DEC-33).
 * 나중에 반환 기록이 바뀌어도 이 분석 결과는 당시 값으로 남는다.
 */
public record AnalysisInput(long caseId, int caseRevision, long leaseVersionId, long deposit, long remaining,
                            List<FactEntry> facts) {

    public AnalysisInput {
        facts = List.copyOf(facts);
    }

    public FactEntry fact(FactKey key) {
        return facts.stream().filter(f -> f.key() == key).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no fact " + key));
    }
}
