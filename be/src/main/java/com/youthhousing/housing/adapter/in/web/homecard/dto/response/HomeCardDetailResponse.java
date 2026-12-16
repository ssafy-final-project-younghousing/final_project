package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.homecard.HomeDetail;
import com.youthhousing.housing.application.result.homecard.HomeItem;
import com.youthhousing.housing.application.result.market.BuildingView;

import io.swagger.v3.oas.annotations.media.Schema;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "HomeCardDetailResponse")
public record HomeCardDetailResponse(
        HomeItem card, BuildingView buildingSummary, ExpenseSnapshot latestExpenseSummary) {
    public static HomeCardDetailResponse from(HomeDetail result) {
        return new HomeCardDetailResponse(
                result.card(), result.buildingSummary(), result.latestExpenseSummary());
    }
}
