package com.youthhousing.common.error;

import org.springframework.http.HttpStatus;

/** 오류 코드 카탈로그. Feature 1·2와 겹치는 코드는 같은 이름을 쓴다 (DEC-44). 새 기능을 구현할 때 필요한 코드만 추가한다. */
public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 형식을 확인해 주세요."),
    LEASE_VALIDATION(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),
    REFUND_VALIDATION(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),
    REFUND_EXCEEDS_REMAINING(HttpStatus.BAD_REQUEST, "반환금이 남은 보증금보다 많습니다."),
    CONSULTATION_VALIDATION(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),

    AUTH_REQUIRED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    AUTH_REFRESH_INVALID(HttpStatus.UNAUTHORIZED, "로그인이 만료되었습니다. 다시 로그인해 주세요."),
    KAKAO_CODE_INVALID(HttpStatus.UNAUTHORIZED, "카카오 로그인 정보가 만료되었습니다. 다시 로그인해 주세요."),

    POLICY_NOT_FOUND(HttpStatus.NOT_FOUND, "정책을 찾을 수 없습니다."),
    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "모집공고를 찾을 수 없습니다."),
    POLICY_VERSION_CONFLICT(HttpStatus.CONFLICT, "정책 자료가 변경되었습니다. 비교를 다시 실행해 주세요."),

    HOME_CARD_NOT_FOUND(HttpStatus.NOT_FOUND, "집 카드를 찾을 수 없습니다."),
    LEASE_NOT_FOUND(HttpStatus.NOT_FOUND, "계약을 찾을 수 없습니다."),
    REFUND_NOT_FOUND(HttpStatus.NOT_FOUND, "반환 기록을 찾을 수 없습니다."),
    CONSULTATION_NOT_FOUND(HttpStatus.NOT_FOUND, "상담을 찾을 수 없습니다."),

    LEASE_REVISION_CONFLICT(HttpStatus.CONFLICT, "다른 곳에서 먼저 수정되었습니다. 최신 내용을 다시 불러와 주세요."),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "같은 요청 키로 다른 내용이 이미 처리되었습니다."),
    CONSULTATION_STATE_CONFLICT(HttpStatus.CONFLICT, "지금 상담 상태에서는 할 수 없는 요청입니다. 상담을 다시 불러와 주세요."),

    /** Feature 1·2와 같은 코드 (DEC-44). 분석을 시작하는 요청은 사용자당 분당 10회 (OQ-12) */
    AI_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),

    KAKAO_PROVIDER_ERROR(HttpStatus.BAD_GATEWAY, "카카오 로그인 서버와 연결하지 못했습니다. 잠시 후 다시 시도해 주세요."),

    /** DB 연결 불가 등 일시 장애. Feature 1·2 카탈로그와 같은 코드 */
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "서비스가 일시적으로 불안정합니다. 잠시 후 다시 시도해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
