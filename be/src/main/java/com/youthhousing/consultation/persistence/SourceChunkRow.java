package com.youthhousing.consultation.persistence;

import com.youthhousing.consultation.domain.SourceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** source_chunk 테이블 한 행 (법령·판례·기관 안내 원문 조각) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SourceChunkRow {
    private Long chunkId;
    private SourceType sourceType;
    private String title;
    private String sourceVersion;
    private String locator;
    private String sourceUrl;
    private String content;
}
