package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.SourceChunk;
import java.util.List;

/**
 * 분석기 포트. 구현은 consultation.ai 패키지 (GMS Responses 또는 명시적 테스트용 규칙 기반).
 * 결과는 초안일 뿐이며, 서버가 인용을 검증한 뒤에 저장한다 ({@link com.youthhousing.consultation.domain.CitationVerifier}).
 */
public interface ConsultationAnalyzer {

    /** 실패하면 예외를 던진다. 호출하는 쪽이 FAILED(AI_UNAVAILABLE)로 표시한다 */
    AnalyzerOutput analyze(AnalysisInput input, List<SourceChunk> sources);

    /** ai_analysis.model_version에 남길 값 */
    String modelVersion();
}
