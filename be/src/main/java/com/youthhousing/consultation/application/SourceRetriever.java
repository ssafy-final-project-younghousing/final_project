package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceChunk;
import java.util.List;

/** 계약 사실·질문에 맞는 신뢰 원문 검색. 반환된 원문만 인용 검증에 사용한다. */
public interface SourceRetriever {

    List<SourceChunk> retrieve(AnalysisInput input);

    default List<SourceChunk> retrieve(AnalysisInput input, String question) {
        return retrieve(input);
    }
}
