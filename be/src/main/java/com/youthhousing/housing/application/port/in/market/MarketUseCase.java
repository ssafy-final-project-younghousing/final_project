package com.youthhousing.housing.application.port.in.market;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.ClusterResult;
import com.youthhousing.housing.application.result.market.TransactionResult;

import java.math.BigDecimal;

public interface MarketUseCase {
    ClusterResult dongClusters(
            BigDecimal swLat,
            BigDecimal swLng,
            BigDecimal neLat,
            BigDecimal neLng,
            PropertyType propertyType,
            LeaseType leaseType,
            String areaBucket,
            int months);

    TransactionResult dongTransactions(
            String bjdCode,
            PropertyType propertyType,
            LeaseType leaseType,
            int months,
            BigDecimal areaM2,
            BigDecimal areaTolerancePct,
            String areaBucket,
            int page,
            int size);

    AddressResult addressSearch(String query, int size);

    BuildingView buildingLookup(
            String sggCode, String bjdongCode, String platGbCd, String bun, String ji);
}
