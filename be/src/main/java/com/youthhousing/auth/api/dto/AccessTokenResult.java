package com.youthhousing.auth.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** refresh 응답. 새 Refresh 토큰은 본문이 아니라 Set-Cookie(HttpOnly)로만 내려간다. */
@Schema(name = "AccessToken", requiredProperties = { "accessToken", "tokenType", "expiresIn" })
public record AccessTokenResult(
        String accessToken,
        @Schema(allowableValues = "Bearer") String tokenType,
        @Schema(description = "만료까지 남은 초", example = "3600") long expiresIn) {
}