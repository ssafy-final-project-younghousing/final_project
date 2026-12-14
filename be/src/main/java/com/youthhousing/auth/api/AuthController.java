package com.youthhousing.auth.api;

import com.youthhousing.auth.api.dto.KakaoLoginRequest;
import com.youthhousing.auth.api.dto.LoginResult;
import com.youthhousing.auth.application.AuthService;
import com.youthhousing.auth.application.AuthService.LoginOutcome;
import com.youthhousing.auth.token.RefreshTokenCookies;
import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 공통 Auth · 카카오 로그인. 설계 원본은 static/openapi/feat3-feat4.yaml의 Auth 태그. */
@Tag(name = "Auth", description = "카카오 소셜 로그인, 토큰 재발급, 로그아웃")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenCookies refreshTokenCookies;

    public AuthController(AuthService authService, RefreshTokenCookies refreshTokenCookies) {
        this.authService = authService;
        this.refreshTokenCookies = refreshTokenCookies;
    }

    // ───────────── Swagger 문서용 설명 (동작에는 영향 없음) ─────────────
    @Operation(operationId = "loginWithKakao", summary = "카카오 인가 코드로 로그인", description = """
            fe가 카카오 인가 페이지에서 받은 code를 전달하면, be가 카카오 토큰 교환과 사용자 조회를 거쳐
            자체 Access JWT를 발급합니다. 처음 로그인한 사용자는 users에 새로 등록하고 isNewUser=true를 돌려줍니다.
            Refresh 토큰은 본문이 아니라 Set-Cookie(HttpOnly)로만 내려갑니다.""")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "로그인 성공", headers = @Header(name = HttpHeaders.SET_COOKIE,
            description = "refresh_token=<opaque>; Path=/api/auth; HttpOnly; Secure; SameSite=Lax; Max-Age=1209600",
            schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "INVALID_REQUEST (authorizationCode·redirectUri 누락)",
            content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "KAKAO_CODE_INVALID: 만료되었거나 이미 사용한 인가 코드, 또는 등록되지 않은 redirectUri",
            content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "502", description = "KAKAO_PROVIDER_ERROR: 카카오 인증 서버 오류 또는 타임아웃",
            content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    // ───────────── 실제 동작 ─────────────
    @PostMapping("/kakao/login")
    public ResponseEntity<ApiEnvelope<LoginResult>> loginWithKakao(@Valid @RequestBody KakaoLoginRequest request) {
        LoginOutcome outcome = authService.loginWithKakao(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookies.issue(outcome.refreshToken()).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(ApiEnvelope.ok(outcome.result()));
    }
}