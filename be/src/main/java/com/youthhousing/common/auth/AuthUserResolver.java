package com.youthhousing.common.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;

/**
 * 요청에서 로그인 사용자 ID를 꺼낸다. 구현이 여럿이면 {@code @Order} 순서로 시도해 처음 찾은 값을 쓴다.
 * <ul>
 *   <li>{@code BearerTokenAuthUserResolver}: Access JWT (모든 프로필, 먼저 시도)</li>
 *   <li>{@link DevHeaderAuthUserResolver}: X-Dev-User-Id 헤더 (local 프로필 전용)</li>
 * </ul>
 */
public interface AuthUserResolver {

    Optional<Long> resolve(HttpServletRequest request);
}
