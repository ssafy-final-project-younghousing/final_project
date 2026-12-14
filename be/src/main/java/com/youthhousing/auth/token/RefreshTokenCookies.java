package com.youthhousing.auth.token;

import com.youthhousing.auth.config.AuthProperties;
import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * {@code refresh_token=<opaque>; Path=/api/auth; HttpOnly; Secure; SameSite=Lax; Max-Age=1209600}.
 * Path를 /api/auth로 좁혀 재발급·로그아웃 요청에만 실린다. 로그아웃·탈퇴 때는 Max-Age=0으로 지운다.
 */
@Component
public class RefreshTokenCookies {

    public static final String NAME = "refresh_token";
    static final String PATH = "/api/auth";

    private final Duration ttl;
    private final boolean secure;

    public RefreshTokenCookies(AuthProperties properties) {
        this.ttl = properties.refreshToken().ttl();
        this.secure = properties.refreshToken().cookieSecure();
    }

    public ResponseCookie issue(String token) {
        return build(token, ttl);
    }

    public ResponseCookie clear() {
        return build("", Duration.ZERO);
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .path(PATH)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .maxAge(maxAge)
                .build();
    }
}
