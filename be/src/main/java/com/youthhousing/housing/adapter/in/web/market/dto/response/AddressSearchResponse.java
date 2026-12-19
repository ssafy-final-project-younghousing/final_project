package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.AddressItem;
import com.youthhousing.housing.application.result.market.AddressResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 지도 탐색의 주소 검색에서 주소 후보와 추가 결과 존재 여부를 반환합니다. */
@Schema(name = "AddressSearchResponse")
public record AddressSearchResponse(
    List<AddressItem> items,
    boolean hasMore) {

    public static AddressSearchResponse from(AddressResult result) {
        return new AddressSearchResponse(result.items(), result.hasMore());
    }
}
