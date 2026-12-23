package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.HexDiagnostics;
import com.youthhousing.housing.application.result.market.HexUnmatchedDong;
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
    @Schema(description = "집계 방식 및 버전 (COMPLEX_V2, HYBRID_V2, DONG_V1)")
    String aggregationVersion,
    List<HexClusterItem> items,
    @Schema(description = "좌표 미매칭 등으로 셀에 귀속되지 않은 동별 거래 건수 요약")
    List<HexUnmatchedDong> unmatchedDongs,
    HexDiagnostics diagnostics) {

    public static HexClustersResponse from(HexClusterResult result) {
        return new HexClustersResponse(
            result.resolution(),
            result.propertyType(),
            result.leaseType(),
            result.months(),
            result.maxMonthlyBudgetManwon(),
            result.aggregationVersion(),
            result.items(),
            result.unmatchedDongs() == null ? List.of() : result.unmatchedDongs(),
            result.diagnostics());
    }
}
