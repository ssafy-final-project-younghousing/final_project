package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.Dong;
import com.youthhousing.housing.application.result.market.RentSummary;
import com.youthhousing.housing.application.result.market.TransactionItem;
import com.youthhousing.housing.application.result.market.TransactionResult;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "TransactionsResponse")
public record TransactionsResponse(
        Dong dong,
        String sampleStatus,
        int sampleCount,
        RentSummary summary,
        List<TransactionItem> items,
        int page,
        int size,
        long total,
        boolean hasMore) {
    public static TransactionsResponse from(TransactionResult result) {
        return new TransactionsResponse(
                result.dong(),
                result.sampleStatus(),
                result.sampleCount(),
                result.summary(),
                result.items(),
                result.page(),
                result.size(),
                result.total(),
                result.hasMore());
    }
}
