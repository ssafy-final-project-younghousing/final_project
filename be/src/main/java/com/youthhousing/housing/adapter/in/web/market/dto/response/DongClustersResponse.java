package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.result.market.ClusterItem;
import com.youthhousing.housing.application.result.market.ClusterResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 지도 탐색에서 현재 지도 영역의 법정동별 거래 집계와 표시 지점을 반환합니다. */
@Schema(name = "DongClustersResponse")
public record DongClustersResponse(
    LeaseType leaseType,
    String areaBucket,
    int months,
    List<ClusterItem> items) {

    public static DongClustersResponse from(ClusterResult result) {
        return new DongClustersResponse(
            result.leaseType(), result.areaBucket(), result.months(), result.items());
    }
}
