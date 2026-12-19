package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.SourceType;
import com.youthhousing.consultation.persistence.CitationRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** 답변 근거. 검색된 원문과 일치하는 인용만 담는다 (DEC-32) */
@Schema(name = "Citation", requiredProperties = {"citationId", "sourceType", "title", "locator", "sourceVersion", "sourceUrl", "quotedText"})
public record CitationView(
        @Schema(description = "source_chunk.chunk_id. 결과의 citationIds가 이 값을 가리킨다") long citationId,
        SourceType sourceType,
        @Schema(description = "법령명·조문, 사건번호, 안내 문서 제목") String title,
        @Schema(description = "조문 번호 또는 페이지") String locator,
        @Schema(description = "법령 시행일, 판례 선고일 또는 자료 버전") String sourceVersion,
        String sourceUrl,
        @Schema(description = "답변이 인용한 원문 구절") String quotedText) {

    public static CitationView from(CitationRow row) {
        return new CitationView(row.getChunkId(), row.getSourceType(), row.getTitle(), row.getLocator(),
                row.getSourceVersion(), row.getSourceUrl(), row.getQuotedText());
    }
}
