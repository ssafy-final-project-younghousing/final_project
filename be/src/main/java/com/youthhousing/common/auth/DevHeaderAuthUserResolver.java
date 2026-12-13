package com.youthhousing.common.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * <b>local 프로필 전용</b> 임시 인증. {@code X-Dev-User-Id: 1} 헤더의 값을 로그인 사용자로 본다.
 * JWT 인증(DEC-45)을 구현하면 삭제한다. 운영에서는 절대 켜지 않는다.
 */
@Component
@Profile("local")
public class DevHeaderAuthUserResolver implements AuthUserResolver {

    public static final String HEADER = "X-Dev-User-Id";

    @Override
    public Optional<Long> resolve(HttpServletRequest request) {
        String value = request.getHeader(HEADER);
        if (value == null) {
            return Optional.empty();
        }
        try {
            long userId = Long.parseLong(value.trim());
            return userId > 0 ? Optional.of(userId) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
