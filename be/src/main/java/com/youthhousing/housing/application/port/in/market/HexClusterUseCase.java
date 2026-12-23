package com.youthhousing.housing.application.port.in.market;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import java.util.List;

/** H3 육각형 공간 클러스터 조회 유스케이스. */
public interface HexClusterUseCase {
    HexClusterResult hexClusters(
        int resolution,
        List<String> hexIds,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long maxMonthlyBudgetManwon);
}
