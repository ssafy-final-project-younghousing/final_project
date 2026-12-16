package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.homecard.HomeChanged;
import com.youthhousing.housing.application.result.homecard.HomeItem;

import io.swagger.v3.oas.annotations.media.Schema;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "HomeCardUpdateResponse")
public record HomeCardUpdateResponse(HomeItem card, boolean expenseStaleUpdated) {
    public static HomeCardUpdateResponse from(HomeChanged result) {
        return new HomeCardUpdateResponse(result.card(), result.expenseStaleUpdated());
    }
}
