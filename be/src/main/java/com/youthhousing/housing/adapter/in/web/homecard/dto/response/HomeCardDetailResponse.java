package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.homecard.HomeDetail;
import com.youthhousing.housing.application.result.homecard.HomeItem;
import com.youthhousing.housing.application.result.market.BuildingView;
import io.swagger.v3.oas.annotations.media.Schema;

/** 관심 주택 등록·상세 조회에서 집 카드와 건물·최근 월 부담 요약을 반환합니다. */
@Schema(name = "HomeCardDetailResponse")
public record HomeCardDetailResponse(
    HomeItem card,
    BuildingView buildingSummary,
    ExpenseSnapshot latestExpenseSummary) {

    public static HomeCardDetailResponse from(HomeDetail result) {
        return new HomeCardDetailResponse(
            result.card(), result.buildingSummary(), result.latestExpenseSummary());
    }
}
