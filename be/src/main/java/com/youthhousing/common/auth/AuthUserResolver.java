package com.youthhousing.common.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;

/**
 * 요청에서 로그인 사용자 ID를 꺼낸다.
 * 지금은 local 개발용 헤더 구현만 있고, 공통 Auth 모듈(DEC-45)에서 JWT 구현으로 바꾼다.
 */
public interface AuthUserResolver {

    Optional<Long> resolve(HttpServletRequest request);
}
