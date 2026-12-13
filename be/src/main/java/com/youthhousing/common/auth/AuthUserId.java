package com.youthhousing.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 파라미터에 로그인 사용자 ID({@code users.user_id})를 주입한다.
 * 본문·쿼리의 userId는 받지 않는다 (DEC-41). 인증되지 않았으면 401 AUTH_REQUIRED.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthUserId {
}
