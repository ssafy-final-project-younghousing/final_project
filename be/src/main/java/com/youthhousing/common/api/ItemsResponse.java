package com.youthhousing.common.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 페이징 없는 목록 응답의 data 부분 {@code { "items": [...] }}. */
@Schema(requiredProperties = {"items"})
public record ItemsResponse<T>(List<T> items) {
}
