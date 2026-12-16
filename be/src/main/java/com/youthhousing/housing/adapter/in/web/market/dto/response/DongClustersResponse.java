package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.result.market.ClusterItem;
import com.youthhousing.housing.application.result.market.ClusterResult;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "DongClustersResponse")
public record DongClustersResponse(
        LeaseType leaseType, String areaBucket, int months, List<ClusterItem> items) {
    public static DongClustersResponse from(ClusterResult result) {
        return new DongClustersResponse(
                result.leaseType(), result.areaBucket(), result.months(), result.items());
    }
}
