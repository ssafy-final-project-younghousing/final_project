package com.youthhousing.housingsupport.api.common.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 정책 검색·모집공고 목록 조회에서 검색 결과와 페이지 정보를 반환합니다. */
@Schema(name = "PageResult")
public record PageResponse<T>(
    List<T> items,
    int page,
    int size,
    long total,
    boolean hasMore) {}
