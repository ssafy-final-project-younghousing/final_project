package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.AddressItem;
import com.youthhousing.housing.application.result.market.AddressResult;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "AddressSearchResponse")
public record AddressSearchResponse(List<AddressItem> items, boolean hasMore) {
    public static AddressSearchResponse from(AddressResult result) {
        return new AddressSearchResponse(result.items(), result.hasMore());
    }
}
