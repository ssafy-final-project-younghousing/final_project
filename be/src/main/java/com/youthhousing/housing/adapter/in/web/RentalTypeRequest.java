package com.youthhousing.housing.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.youthhousing.housing.domain.HomeLeaseType;

import java.util.Locale;

/** 임대 유형의 HTTP 입력입니다. 기존 WOLSE 요청은 월세로 호환합니다. */
public enum RentalTypeRequest {
    MONTHLY_RENT,
    JEONSE;

    @JsonCreator
    public static RentalTypeRequest fromValue(String value) {
        String normalized = value.toUpperCase(Locale.ROOT);
        return valueOf("WOLSE".equals(normalized) ? "MONTHLY_RENT" : normalized);
    }

    public HomeLeaseType toDomain() {
        return HomeLeaseType.valueOf(name());
    }
}
