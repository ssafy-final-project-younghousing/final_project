package com.youthhousing.auth.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(requiredProperties = {"nickname"})
public record UserProfileUpdateRequest(
        @Schema(description = "새 닉네임. 앞뒤 공백을 지운 뒤 1~20자", example = "새 닉네임")
        @NotNull(message = "필수 값입니다.") String nickname) {
}
