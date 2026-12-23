package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.HexDiagnostics;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** H3 육각형 생활권 시세 클러스터 및 실시간 캐시 진단 지표 응답. */
@Schema(name = "HexClustersResponse")
public record HexClustersResponse(
    int resolution,
    PropertyType propertyType,
    LeaseType leaseType,
    int months,
    Long maxMonthlyBudgetManwon,
    List<HexClusterItem> items,
    HexDiagnostics diagnostics) {

    public static HexClustersResponse from(HexClusterResult result) {
        return new HexClustersResponse(
            result.resolution(),
            result.propertyType(),
            result.leaseType(),
            result.months(),
            result.maxMonthlyBudgetManwon(),
            result.items(),
            result.diagnostics());
    }
}
