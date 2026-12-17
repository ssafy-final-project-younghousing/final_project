package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.Dong;
import com.youthhousing.housing.application.result.market.RentSummary;
import com.youthhousing.housing.application.result.market.TransactionItem;
import com.youthhousing.housing.application.result.market.TransactionResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 주변 거래·거래 더 보기에서 법정동별 실거래 목록과 요약·페이지 정보를 반환합니다. */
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
