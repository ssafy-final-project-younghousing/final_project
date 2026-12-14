package com.youthhousing.common.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * local 외 프로필의 기본값: JWT 인증(DEC-45)이 생기기 전까지 모든 요청을 비로그인으로 본다 (401).
 * 개발용 헤더 인증이 운영에 새어 나가지 않게 하는 안전장치다.
 */
@Component
@Profile("!local")
public class UnauthenticatedAuthUserResolver implements AuthUserResolver {

    @Override
    public Optional<Long> resolve(HttpServletRequest request) {
        return Optional.empty();
    }
}
