package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.application.ConsultationProperties;
import com.youthhousing.consultation.application.SourceRetriever;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.consultation.persistence.SourceChunkRow;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * 관련도 순 원문 검색. 1차로 DB 전문검색(MySQL ngram FULLTEXT / TiDB FTS_MATCH_WORD)을 쓰고,
 * 결과가 없거나 전문검색 자체가 실패하면 부분 일치 대체 검색을 쓴다. ID 순서로 원문 후보를 자르지 않는다.
 */
@Component
public class DatabaseSourceRetriever implements SourceRetriever {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSourceRetriever.class);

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
        List<SourceChunkRow> rows = fullText(query);
        if (rows.isEmpty()) {
            List<String> keywords = query.keywords();
            if (!keywords.isEmpty()) {
                rows = mapper.searchSourceChunksByKeywords(keywords, query.focus(), maxSources);
            }
        }
        return rows.stream()
            .map(row -> new SourceChunk(row.getChunkId(), row.getSourceType(), row.getTitle(), row.getLocator(),
                row.getSourceVersion(), row.getSourceUrl(), row.getContent()))
            .toList();
    }

    /** 전문검색 함수·인덱스가 없는 DB에서도 상담이 멈추지 않도록 실패를 빈 결과로 바꾸고 원인만 남긴다. */
    private List<SourceChunkRow> fullText(RetrievalQuery query) {
        try {
            return mapper.searchSourceChunks(query.text(), query.focus(), maxSources);
        } catch (DataAccessException failure) {
            log.warn("전문검색 실패, 부분 일치 검색으로 대체합니다: {}", failure.getMostSpecificCause().getMessage());
            return List.of();
        }
    }
}
