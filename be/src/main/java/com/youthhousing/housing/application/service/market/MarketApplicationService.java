package com.youthhousing.housing.application.service.market;

import com.youthhousing.housing.application.port.in.market.MarketUseCase;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.ClusterResult;
import com.youthhousing.housing.application.result.market.TransactionResult;

import java.math.BigDecimal;

public final class MarketApplicationService implements MarketUseCase {
    private final MarketDataPort dataPort;

    public MarketApplicationService(MarketDataPort dataPort) {
        this.dataPort = dataPort;
    }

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
        return dataPort.dongClusters(
                swLat, swLng, neLat, neLng, propertyType, leaseType, areaBucket, months);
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
        return dataPort.dongTransactions(
                bjdCode,
                propertyType,
                leaseType,
                months,
                areaM2,
                areaTolerancePct,
                areaBucket,
                page,
                size);
    }

    @Override
    public AddressResult addressSearch(String query, int size) {
        return dataPort.addressSearch(query, size);
    }

    @Override
    public BuildingView buildingLookup(
            String sggCode, String bjdongCode, String platGbCd, String bun, String ji) {
        return dataPort.buildingLookup(sggCode, bjdongCode, platGbCd, bun, ji);
    }
}
