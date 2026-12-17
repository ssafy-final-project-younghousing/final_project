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

/** 거래 비교 화면에서 저장한 집과 주변 실거래의 비교 결과·표본·근거를 반환합니다. */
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
