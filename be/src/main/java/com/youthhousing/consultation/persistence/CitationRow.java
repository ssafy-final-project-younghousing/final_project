package com.youthhousing.consultation.persistence;

import com.youthhousing.consultation.domain.SourceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** analysis_citation + source_chunk 조인 결과 (응답의 citations 한 줄) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitationRow {
    private Long chunkId;
    private SourceType sourceType;
    private String title;
    private String locator;
    private String sourceVersion;
    private String sourceUrl;
    private String quotedText;
}
