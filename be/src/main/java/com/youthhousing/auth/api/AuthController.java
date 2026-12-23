package com.youthhousing.auth.api;

import com.youthhousing.auth.api.dto.AccessTokenResult;
import com.youthhousing.auth.api.dto.KakaoLoginRequest;
import com.youthhousing.auth.api.dto.LoginResult;
import com.youthhousing.auth.application.AuthService;
import com.youthhousing.auth.application.AuthService.LoginOutcome;
import com.youthhousing.auth.application.AuthService.RefreshOutcome;
import com.youthhousing.auth.token.RefreshTokenCookies;
import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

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
    @ApiResponse(responseCode = "200", description = "로그인 성공", headers = @Header(name = HttpHeaders.SET_COOKIE, description = "refresh_token=<opaque>; Path=/api/auth; HttpOnly; Secure; SameSite=Lax; Max-Age=1209600", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "INVALID_REQUEST (authorizationCode·redirectUri 누락)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "KAKAO_CODE_INVALID: 만료되었거나 이미 사용한 인가 코드, 또는 등록되지 않은 redirectUri", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "502", description = "KAKAO_PROVIDER_ERROR: 카카오 인증 서버 오류 또는 타임아웃", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    // ───────────── 실제 동작 ─────────────
    @PostMapping("/kakao/login")
    public ResponseEntity<ApiEnvelope<LoginResult>> loginWithKakao(@Valid @RequestBody KakaoLoginRequest request) {
        LoginOutcome outcome = authService.loginWithKakao(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        refreshTokenCookies.issue(outcome.refreshToken()).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(ApiEnvelope.ok(outcome.result()));
    }

    @Operation(summary = "서버 설정으로 카카오 로그인 시작")
    @ApiResponse(responseCode = "302", description = "카카오 인가 페이지로 이동")
    @GetMapping("/kakao/start")
    public ResponseEntity<Void> kakaoStart(@RequestParam("state") java.util.UUID state) {
        return ResponseEntity.status(302)
            .header(HttpHeaders.LOCATION, authService.authorizationUrl(state))
            .header(HttpHeaders.CACHE_CONTROL, "no-store").build();
    }

    /** 카카오가 인가 코드를 전달하는 서버 전용 콜백. 토큰 교환과 자체 JWT 발급을 모두 백엔드에서 수행한다. */
    @GetMapping("/kakao/callback")
    public ResponseEntity<Void> kakaoCallback(@RequestParam(required = false) String code,
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String state) {
        String callbackUri = authService.kakaoCallbackUri();
        if (error != null || code == null || code.isBlank()) {
            return redirect(frontendUrl("/auth/kakao/callback?reason=cancelled"));
        }
        try {
            LoginOutcome outcome = authService.loginWithKakao(new KakaoLoginRequest(code, callbackUri));
            var targetBuilder = UriComponentsBuilder.fromUriString(authService.frontendBaseUrl())
                    .path("/auth/kakao/callback")
                    .queryParam("state", state == null ? "" : state)
                    .build().encode();
            String target = targetBuilder.toUriString();
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, target)
                    .header(HttpHeaders.SET_COOKIE, refreshTokenCookies.issue(outcome.refreshToken()).toString())
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .build();
        } catch (RuntimeException failure) {
            return redirect(frontendUrl("/auth/kakao/callback?reason=failed"));
        }
    }

    private ResponseEntity<Void> redirect(String location) {
        return ResponseEntity.status(302).header(HttpHeaders.LOCATION, location).build();
    }

    private String frontendUrl(String path) {
        return authService.frontendBaseUrl() + path;
    }

    @Operation(operationId = "refreshAccessToken", summary = "Access 토큰 재발급", description = """
            refresh_token 쿠키로 새 Access 토큰을 발급합니다. Refresh 토큰은 재발급할 때마다 교체(rotation)되며,
            이미 교체된 토큰을 다시 쓰면 해당 사용자의 Refresh 토큰을 모두 무효화합니다.
            같은 쿠키로 동시에 두 번 부르면 두 번째가 재사용으로 감지되므로, fe는 한 번에 하나만 보내야 합니다.""")
    @SecurityRequirement(name = "refreshCookie")
    @ApiResponse(responseCode = "200", description = "재발급 성공", headers = @Header(name = HttpHeaders.SET_COOKIE, description = "새 refresh_token (옛 쿠키를 덮어씀)", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "401", description = "AUTH_REFRESH_INVALID: 쿠키가 없거나, 만료·교체·무효화된 Refresh 토큰", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/refresh")
    public ResponseEntity<ApiEnvelope<AccessTokenResult>> refresh(
            @Parameter(hidden = true) @CookieValue(name = RefreshTokenCookies.NAME, required = false) String refreshToken) {
        RefreshOutcome outcome = authService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        refreshTokenCookies.issue(outcome.refreshToken()).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(ApiEnvelope.ok(outcome.result()));
    }

    @Operation(operationId = "logout", summary = "로그아웃", description = "현재 Refresh 토큰을 무효화하고 쿠키를 지웁니다. 쿠키가 없어도 204로 응답합니다(멱등).")
    @SecurityRequirement(name = "refreshCookie")
    @ApiResponse(responseCode = "204", description = "로그아웃 완료", headers = @Header(name = HttpHeaders.SET_COOKIE, description = "refresh_token=; Path=/api/auth; Max-Age=0 (쿠키 삭제)", schema = @Schema(type = "string")))
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true) @CookieValue(name = RefreshTokenCookies.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookies.clear().toString())
                .build();
    }
}
