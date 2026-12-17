package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceChunk;
import java.util.List;

/** 근거 원문 검색 포트. 지금은 DB(source_chunk), #23에서 Chroma 벡터 검색으로 바꾼다 (OQ-13) */
public interface SourceRetriever {

    List<SourceChunk> retrieve(AnalysisInput input);
}
