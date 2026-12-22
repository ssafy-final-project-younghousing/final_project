package com.youthhousing.common.auth;

import com.youthhousing.auth.persistence.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * <b>local 프로필 전용</b> 임시 인증. {@code X-Dev-User-Id: 1} 헤더의 값을 로그인 사용자로 본다.
 * Bearer 토큰이 없거나 유효하지 않을 때만 쓰인다. 카카오 키 없이 API를 시험하는 용도이며,
 * fe가 카카오 로그인으로 붙으면 삭제한다. 운영에서는 절대 켜지 않는다.
 */
@Component
@Profile("local")
@Order(Ordered.LOWEST_PRECEDENCE)
public class DevHeaderAuthUserResolver implements AuthUserResolver {

    private final UserMapper users;

    public DevHeaderAuthUserResolver(UserMapper users) {
        this.users = users;
    }

    public static final String HEADER = "X-Dev-User-Id";

    @Override
    public Optional<Long> resolve(HttpServletRequest request) {
        String value = request.getHeader(HEADER);
        if (value == null || request.getHeader("Authorization") != null) {
            return Optional.empty();
        }
        try {
            long userId = Long.parseLong(value.trim());
            return userId > 0 && users.findActiveById(userId).isPresent() ? Optional.of(userId) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
