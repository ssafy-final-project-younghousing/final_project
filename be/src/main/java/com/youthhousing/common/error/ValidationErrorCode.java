package com.youthhousing.common.error;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러(또는 메서드)에서 발생한 입력값 오류에 쓸 오류 코드를 지정한다.
 * 예: 계약 API는 {@code LEASE_VALIDATION}. 지정하지 않으면 {@code INVALID_REQUEST}.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidationErrorCode {

    ErrorCode value();
}
