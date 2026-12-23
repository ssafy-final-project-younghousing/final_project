package com.youthhousing.consultation.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.youthhousing.consultation.application.ConsultationProperties;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.SourceType;
import com.youthhousing.consultation.persistence.ConsultationMapper;
import com.youthhousing.consultation.persistence.SourceChunkRow;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

class DatabaseSourceRetrieverTest {

    private final ConsultationMapper mapper = mock(ConsultationMapper.class);
    private final DatabaseSourceRetriever retriever = new DatabaseSourceRetriever(mapper,
        new ConsultationProperties("gms", new ConsultationProperties.Analysis(Duration.ofMinutes(5), 10, 1, 20, 20)));
    private final AnalysisInput input = mock(AnalysisInput.class);
    private final SourceChunkRow row = new SourceChunkRow(1L, SourceType.LAW, "주택임대차보호법 제3조(대항력 등)",
        "2026-01-02", "제3조 제1항", "https://www.law.go.kr", "주민등록을 마친 때에는");

    @Test
    void 전문검색_결과가_있으면_대체검색을_하지않는다() {
        when(mapper.searchSourceChunks(anyString(), anyString(), anyInt())).thenReturn(List.of(row));

        assertThat(retriever.retrieve(input, "전입신고 안 했어요")).hasSize(1);
        verify(mapper, never()).searchSourceChunksByKeywords(anyList(), anyString(), anyInt());
    }

    @Test
    void 전문검색이_비면_부분일치로_찾는다() {
        when(mapper.searchSourceChunks(anyString(), anyString(), anyInt())).thenReturn(List.of());
        when(mapper.searchSourceChunksByKeywords(anyList(), anyString(), anyInt())).thenReturn(List.of(row));

        assertThat(retriever.retrieve(input, "전입신고와 확정일자 안 받았는데 보증금 다 받을 수 있어?"))
            .singleElement().satisfies(chunk -> assertThat(chunk.chunkId()).isEqualTo(1L));
    }

    @Test
    void 전문검색이_DB오류로_실패해도_부분일치로_찾는다() {
        when(mapper.searchSourceChunks(anyString(), anyString(), anyInt()))
            .thenThrow(new DataAccessResourceFailureException("FTS_MATCH_WORD unsupported"));
        when(mapper.searchSourceChunksByKeywords(anyList(), anyString(), anyInt())).thenReturn(List.of(row));

        assertThat(retriever.retrieve(input, "어떤 서류를 준비해야 하나요?")).hasSize(1);
    }
}
