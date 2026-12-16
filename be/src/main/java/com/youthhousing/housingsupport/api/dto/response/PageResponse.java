package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 주거 지원 목록의 페이지 응답입니다. */
@Schema(name = "PageResult")
public record PageResponse<T>(List<T> items, int page, int size, long total, boolean hasMore) {}
