package com.youthhousing.housing.application.exception;

/** HTTP 상태와 무관한 미구현 업무 예외입니다. 웹 어댑터가 503으로 변환합니다. */
public final class FeatureNotImplementedException extends RuntimeException {

    public FeatureNotImplementedException(String operation) {
        super("아직 구현되지 않은 기능: " + operation);
    }
}
