package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.result.homecard.ComparisonCriteria;
import com.youthhousing.housing.application.result.homecard.ComparisonResult;
import com.youthhousing.housing.application.result.homecard.ComparisonStatus;
import com.youthhousing.housing.application.result.homecard.ComparisonSummary;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.TransactionItem;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "HomeComparisonResponse")
public record HomeComparisonResponse(
        long homeCardId,
        ComparisonStatus status,
        Instant asOf,
        int sampleCount,
        LeaseType leaseType,
        String areaBasis,
        ComparisonCriteria criteria,
        ComparisonSummary summary,
        BuildingView buildingSummary,
        List<TransactionItem> items) {
    public static HomeComparisonResponse from(ComparisonResult result) {
        return new HomeComparisonResponse(
                result.homeCardId(),
                result.status(),
                result.asOf(),
                result.sampleCount(),
                result.leaseType(),
                result.areaBasis(),
                result.criteria(),
                result.summary(),
                result.buildingSummary(),
                result.items());
    }
}
