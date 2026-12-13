package com.youthhousing.common.api;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "FieldError", requiredProperties = {"field", "reason"})
public record ApiFieldError(
        @Schema(example = "endDate") String field,
        @Schema(example = "종료일은 시작일보다 늦어야 합니다.") String reason) {
}
