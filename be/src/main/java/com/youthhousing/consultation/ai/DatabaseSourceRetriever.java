package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.application.ConsultationProperties;
import com.youthhousing.consultation.application.SourceRetriever;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 근거 검색 1단계: source_chunk에서 앞의 N개를 그대로 넘긴다.
 * 지금은 조문이 몇 개뿐이라 전부 넘겨도 모델 입력에 들어간다. 자료가 늘면 #23에서 Chroma 유사도 검색
 * (컬렉션 deposit_legal_chunks, 문서 ID = chunk_id)으로 바꾼다. 인터페이스가 같아 서비스 코드는 바뀌지 않는다.
 */
@Component
public class DatabaseSourceRetriever implements SourceRetriever {

    private final ConsultationMapper mapper;
    private final int maxSources;

    public DatabaseSourceRetriever(ConsultationMapper mapper, ConsultationProperties properties) {
        this.mapper = mapper;
        this.maxSources = properties.analysis().maxSources();
    }

    @Override
    public List<SourceChunk> retrieve(AnalysisInput input) {
        return mapper.findSourceChunks(maxSources).stream()
                .map(row -> new SourceChunk(row.getChunkId(), row.getSourceType(), row.getTitle(), row.getLocator(),
                        row.getSourceVersion(), row.getSourceUrl(), row.getContent()))
                .toList();
    }
}
