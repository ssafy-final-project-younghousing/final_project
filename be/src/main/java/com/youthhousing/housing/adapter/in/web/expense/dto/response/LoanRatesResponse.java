package com.youthhousing.housing.adapter.in.web.expense.dto.response;

import com.youthhousing.housing.application.result.expense.RateItem;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.RateStatus;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "LoanRatesResponse")
public record LoanRatesResponse(
        String source,
        String requestedPeriod,
        Instant fetchedAt,
        RateStatus status,
        List<String> appliedFilters,
        List<String> omittedFilters,
        List<RateItem> items,
        String disclaimer) {
    public static LoanRatesResponse from(RateResult result) {
        return new LoanRatesResponse(
                result.source(),
                result.requestedPeriod(),
                result.fetchedAt(),
                result.status(),
                result.appliedFilters(),
                result.omittedFilters(),
                result.items(),
                result.disclaimer());
    }
}
