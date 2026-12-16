package com.youthhousing.housing.adapter.in.web.dto.response;

import com.youthhousing.housing.application.result.PageResult;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 목록 조회 결과를 HTTP 페이지 응답으로 변환합니다. */
@Schema(name = "PageResult")
public record PageResponse<T>(List<T> items, int page, int size, long total, boolean hasMore) {
    public static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(
                result.items(), result.page(), result.size(), result.total(), result.hasMore());
    }
}
