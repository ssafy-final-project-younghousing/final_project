package com.youthhousing.auth.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"userId", "nickname"})
public record UserProfile(
        Long userId,
        @Schema(description = "카카오 닉네임 (동의하지 않았으면 서버 기본값)")
        String nickname,
        @Schema(types = {"string", "null"}, format = "uri")
        String profileImageUrl) {
}
