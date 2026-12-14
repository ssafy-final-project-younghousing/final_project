package com.youthhousing.auth.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KakaoLoginRequest(
        @Schema(description = "카카오 인가 페이지에서 받은 code", example = "fJk2...Qx")
        @NotBlank(message = "필수 값입니다.") @Size(max = 512, message = "최대 512자입니다.")
        String authorizationCode,
        @Schema(description = "인가 요청에 쓴 것과 같은 redirect URI. 서버 허용 목록에 있어야 합니다.",
                format = "uri", example = "http://localhost:3000/auth/kakao/callback")
        @NotBlank(message = "필수 값입니다.") @Size(max = 500, message = "최대 500자입니다.")
        String redirectUri) {
}
