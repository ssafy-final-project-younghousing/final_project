package com.youthhousing.housing.application.service.market;

import com.youthhousing.housing.application.port.in.market.HexClusterUseCase;
import com.youthhousing.housing.application.port.out.market.HexClusterPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import java.util.List;
import java.util.Locale;

/** H3 해상도·셀 개수·기간·예산 입력을 검증하고 공간 집계 포트로 위임합니다. */
public class HexClusterApplicationService implements HexClusterUseCase {
    public static final int MAX_CELLS = 120;

    // Dependencies
    private final HexClusterPort port;

    // Constructor
    public HexClusterApplicationService(HexClusterPort port) {
        this.port = port;
    }

    // Business methods
    @Override
    public HexClusterResult hexClusters(
        int resolution,
        List<String> hexIds,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long maxMonthlyBudgetManwon) {
        if (resolution != 7 && resolution != 8) {
            throw new IllegalArgumentException("H3 해상도는 7 또는 8만 지원합니다.");
        }
        if (months < 1 || months > 24) {
            throw new IllegalArgumentException("조회 기간은 1~24개월 범위여야 합니다.");
        }
        if (maxMonthlyBudgetManwon != null && maxMonthlyBudgetManwon < 0) {
            throw new IllegalArgumentException("월 예산은 0원 이상이어야 합니다.");
        }
        if (hexIds == null || hexIds.isEmpty()) {
            throw new IllegalArgumentException("조회할 H3 셀 ID가 비어 있습니다.");
        }
        List<String> normalized = hexIds.stream()
            .filter(id -> id != null && !id.isBlank())
            .map(id -> id.strip().toLowerCase(Locale.ROOT))
            .distinct()
            .sorted()
            .toList();
        if (normalized.isEmpty() || normalized.size() > MAX_CELLS) {
            throw new IllegalArgumentException("H3 셀 개수는 1~" + MAX_CELLS + "개 범위여야 합니다.");
        }
        PropertyType effectiveProperty = propertyType == null ? PropertyType.ALL : propertyType;
        LeaseType effectiveLease = leaseType == null ? LeaseType.MONTHLY_RENT : leaseType;
        return port.hexClusters(
            resolution,
            normalized,
            effectiveProperty,
            effectiveLease,
            months,
            maxMonthlyBudgetManwon);
    }
}
