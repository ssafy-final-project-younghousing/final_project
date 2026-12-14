package com.youthhousing.auth.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Refresh 토큰은 본문이 아니라 Set-Cookie(HttpOnly)로만 내려간다. */
@Schema(requiredProperties = {"accessToken", "tokenType", "expiresIn", "isNewUser", "user"})
public record LoginResult(
        String accessToken,
        @Schema(allowableValues = "Bearer")
        String tokenType,
        @Schema(description = "만료까지 남은 초", example = "3600")
        long expiresIn,
        @Schema(description = "이번 로그인으로 처음 가입했으면 true")
        boolean isNewUser,
        UserProfile user) {

    public static final String BEARER = "Bearer";
}
