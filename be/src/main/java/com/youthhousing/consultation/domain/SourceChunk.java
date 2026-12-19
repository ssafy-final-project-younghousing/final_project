package com.youthhousing.consultation.domain;

/** 검색된 근거 원문 한 조각 (source_chunk). chunkId가 곧 응답의 citationId다 */
public record SourceChunk(long chunkId, SourceType sourceType, String title, String locator,
                          String sourceVersion, String sourceUrl, String content) {
}
