package com.youthhousing.common.api;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 성공 응답 봉투 {@code { "data": ..., "meta": ... }}. Feature 1·2와 같은 형식이다 (DEC-44).
 */
@Schema(requiredProperties = {"data", "meta"})
public record ApiEnvelope<T>(T data, Meta meta) {

    public static <T> ApiEnvelope<T> ok(T data) {
        return new ApiEnvelope<>(data, Meta.normal());
    }
}
