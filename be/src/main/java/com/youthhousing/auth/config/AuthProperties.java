package com.youthhousing.auth.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/** application.yml의 {@code auth.*}. 비밀값(secret, rest-api-key)은 환경 변수로만 주입한다. */
@ConfigurationProperties("auth")
public record AuthProperties(Jwt jwt, RefreshToken refreshToken, Kakao kakao) {

    public AuthProperties {
        java.util.Objects.requireNonNull(kakao, "auth.kakao configuration required");
    }

    public record Jwt(String secret, String issuer, Duration accessTokenTtl) {
    }

    public record RefreshToken(Duration ttl, boolean cookieSecure) {
    }

    public record Kakao(String restApiKey, String clientSecret, List<String> allowedRedirectUris,
                        String authBaseUrl, String apiBaseUrl, String frontendBaseUrl, Duration connectTimeout, Duration readTimeout) {

        public Kakao(String restApiKey, String clientSecret, List<String> allowedRedirectUris,
                String authBaseUrl, String apiBaseUrl, Duration connectTimeout, Duration readTimeout) {
            this(restApiKey, clientSecret, allowedRedirectUris, authBaseUrl, apiBaseUrl,
                    "http://localhost:3000", connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout,
                    readTimeout == null ? Duration.ofSeconds(5) : readTimeout);
        }

        @ConstructorBinding
        public Kakao {
            allowedRedirectUris = allowedRedirectUris == null ? List.of() : List.copyOf(allowedRedirectUris);
            frontendBaseUrl = frontendBaseUrl == null || frontendBaseUrl.isBlank()
                    ? "http://localhost:3000" : frontendBaseUrl;
            connectTimeout = connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout;
            readTimeout = readTimeout == null ? Duration.ofSeconds(5) : readTimeout;
        }

    }
}
