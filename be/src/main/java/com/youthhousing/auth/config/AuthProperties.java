package com.youthhousing.auth.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml의 {@code auth.*}. 비밀값(secret, rest-api-key)은 환경 변수로만 주입한다. */
@ConfigurationProperties("auth")
public record AuthProperties(Jwt jwt, RefreshToken refreshToken, Kakao kakao) {

    public record Jwt(String secret, String issuer, Duration accessTokenTtl) {
    }

    public record RefreshToken(Duration ttl, boolean cookieSecure) {
    }

    public record Kakao(String restApiKey, String clientSecret, List<String> allowedRedirectUris,
                        String authBaseUrl, String apiBaseUrl, Duration connectTimeout, Duration readTimeout) {

        public Kakao {
            allowedRedirectUris = allowedRedirectUris == null ? List.of() : List.copyOf(allowedRedirectUris);
        }
    }
}
