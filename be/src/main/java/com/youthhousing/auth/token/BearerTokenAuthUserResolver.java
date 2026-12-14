package com.youthhousing.auth.token;

import com.youthhousing.common.auth.AuthUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/** {@code Authorization: Bearer <accessToken>}의 sub를 로그인 사용자로 본다 (DEC-45). 모든 프로필에서 켜진다. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BearerTokenAuthUserResolver implements AuthUserResolver {

    private static final String PREFIX = "Bearer ";

    private final AccessTokenProvider accessTokenProvider;

    public BearerTokenAuthUserResolver(AccessTokenProvider accessTokenProvider) {
        this.accessTokenProvider = accessTokenProvider;
    }

    @Override
    public Optional<Long> resolve(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            return Optional.empty();
        }
        String token = header.substring(PREFIX.length()).strip();
        return token.isEmpty() ? Optional.empty() : accessTokenProvider.verify(token);
    }
}
