package com.youthhousing.common.error;

import com.youthhousing.common.api.ApiFieldError;
import java.util.List;

/** 서비스 계층이 던지는 예상된 오류. {@link GlobalExceptionHandler}가 오류 봉투로 바꾼다. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<ApiFieldError> fields;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, List.of());
    }

    public BusinessException(ErrorCode errorCode, List<ApiFieldError> fields) {
        super(errorCode.name());
        this.errorCode = errorCode;
        this.fields = List.copyOf(fields);
    }

    public static BusinessException field(ErrorCode errorCode, String field, String reason) {
        return new BusinessException(errorCode, List.of(new ApiFieldError(field, reason)));
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public List<ApiFieldError> fields() {
        return fields;
    }
}
