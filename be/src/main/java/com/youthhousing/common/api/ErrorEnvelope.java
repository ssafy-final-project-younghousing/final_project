package com.youthhousing.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 실패 응답 봉투 {@code { "error": { code, message, requestId, fields } }}. Feature 1·2와 같은 형식이다 (DEC-44). */
@Schema(name = "ErrorEnvelope", requiredProperties = {"error"})
public record ErrorEnvelope(ErrorBody error) {

    public static ErrorEnvelope of(String code, String message, List<ApiFieldError> fields) {
        return new ErrorEnvelope(new ErrorBody(code, message, RequestIds.current(), fields));
    }

    @Schema(name = "ErrorBody", requiredProperties = {"code", "message", "requestId"})
    public record ErrorBody(
            @Schema(description = "기계가 읽는 오류 코드", example = "LEASE_NOT_FOUND") String code,
            @Schema(description = "사용자에게 보여 줄 한국어 안내", example = "계약을 찾을 수 없습니다.") String message,
            @Schema(format = "uuid") String requestId,
            @Schema(description = "400 입력값 오류일 때 필드별 사유")
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<ApiFieldError> fields) {
    }
}
