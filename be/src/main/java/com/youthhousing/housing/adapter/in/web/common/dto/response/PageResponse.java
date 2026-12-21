package com.youthhousing.housing.adapter.in.web.common.dto.response;

import com.youthhousing.housing.application.result.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 관심 주택 목록·월 부담 이력 조회에서 목록과 페이지 정보를 반환합니다. */
@Schema(name = "PageResult")
public record PageResponse<T>(
    List<T> items,
    int page,
    int size,
    long total,
    boolean hasMore) {

    public static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(
            result.items(), result.page(), result.size(), result.total(), result.hasMore());
    }
}
