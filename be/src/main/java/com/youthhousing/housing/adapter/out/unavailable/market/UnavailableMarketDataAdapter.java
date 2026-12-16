package com.youthhousing.housing.adapter.out.unavailable.market;

import com.youthhousing.housing.application.exception.FeatureNotImplementedException;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.ClusterResult;
import com.youthhousing.housing.application.result.market.TransactionResult;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** 설계 검토 전용 어댑터입니다. 데이터가 준비되지 않았음을 명시적으로 알립니다. */
@Component
@Profile("api-contract")
public final class UnavailableMarketDataAdapter implements MarketDataPort {
    @Override
    public ClusterResult dongClusters(
            BigDecimal swLat,
            BigDecimal swLng,
            BigDecimal neLat,
            BigDecimal neLng,
            PropertyType propertyType,
            LeaseType leaseType,
            String areaBucket,
            int months) {
        throw new FeatureNotImplementedException("dongClusters");
    }

    @Override
    public TransactionResult dongTransactions(
            String bjdCode,
            PropertyType propertyType,
            LeaseType leaseType,
            int months,
            BigDecimal areaM2,
            BigDecimal areaTolerancePct,
            String areaBucket,
            int page,
            int size) {
        throw new FeatureNotImplementedException("dongTransactions");
    }

    @Override
    public AddressResult addressSearch(String query, int size) {
        throw new FeatureNotImplementedException("addressSearch");
    }

    @Override
    public BuildingView buildingLookup(
            String sggCode, String bjdongCode, String platGbCd, String bun, String ji) {
        throw new FeatureNotImplementedException("buildingLookup");
    }
}
