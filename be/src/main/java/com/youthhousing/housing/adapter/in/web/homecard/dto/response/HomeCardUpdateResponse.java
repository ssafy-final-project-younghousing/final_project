package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.homecard.HomeChanged;
import com.youthhousing.housing.application.result.homecard.HomeItem;
import io.swagger.v3.oas.annotations.media.Schema;

/** 관심 주택 조건 수정 후 카드와 기존 월 부담 계산의 갱신 필요 여부를 반환합니다. */
@Schema(name = "HomeCardUpdateResponse")
public record HomeCardUpdateResponse(
    HomeItem card,
    boolean expenseStaleUpdated) {

    public static HomeCardUpdateResponse from(HomeChanged result) {
        return new HomeCardUpdateResponse(result.card(), result.expenseStaleUpdated());
    }
}
