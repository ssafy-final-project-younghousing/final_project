package com.youthhousing.housing.application.port.out.market;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import java.util.List;

/** H3 육각형 집계 조회 출력 포트. */
public interface HexClusterPort {
    HexClusterResult hexClusters(
        int resolution,
        List<String> hexIds,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long maxMonthlyBudgetManwon);
}
