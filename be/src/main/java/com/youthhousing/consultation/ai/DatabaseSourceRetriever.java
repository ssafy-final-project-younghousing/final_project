package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.application.ConsultationProperties;
import com.youthhousing.consultation.application.SourceRetriever;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/** MySQL 한국어 ngram FULLTEXT 관련도 검색. ID 순서로 원문 후보를 자르지 않는다. */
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
        return search(RetrievalQuery.forAnalysis(input));
    }

    @Override
    public List<SourceChunk> retrieve(AnalysisInput input, String question) {
        return search(RetrievalQuery.forQuestion(question));
    }

    private List<SourceChunk> search(RetrievalQuery query) {
        if (query.text().isBlank()) return List.of();
        return mapper.searchSourceChunks(query.text(), query.focus(), maxSources).stream()
            .map(row -> new SourceChunk(row.getChunkId(), row.getSourceType(), row.getTitle(), row.getLocator(),
                row.getSourceVersion(), row.getSourceUrl(), row.getContent()))
            .toList();
    }
}
