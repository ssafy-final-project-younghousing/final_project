package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housing.adapter.out.market.BuildingLedgerAdapter;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.ClusterResult;
import com.youthhousing.housing.application.result.market.Dong;
import com.youthhousing.housing.application.result.market.RentSummary;
import com.youthhousing.housing.application.result.market.TransactionItem;
import com.youthhousing.housing.application.result.market.TransactionResult;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("!api-contract")
public class CachedMarketAdapter implements MarketDataPort {
    private final HousingMapper mapper;
    private final KakaoAddressAdapter addresses;
    private final JsonMapper json;
    private final BuildingLedgerAdapter buildings;

    public CachedMarketAdapter(
        HousingMapper mapper, JsonMapper json, KakaoAddressAdapter addresses,
        BuildingLedgerAdapter buildings) {
        this.mapper = mapper;
        this.json = json;
        this.addresses = addresses;
        this.buildings = buildings;
    }

    public AddressResult addressSearch(String query, int size) {
        return addresses.search(query, size);
    }

    public BuildingView buildingLookup(
        String sggCode, String bjdongCode, String platGbCd, String bun, String ji) {
        return buildings.lookup(sggCode, bjdongCode, platGbCd, bun, ji);
    }

    public ClusterResult dongClusters(
        BigDecimal swLat,
        BigDecimal swLng,
        BigDecimal neLat,
        BigDecimal neLng,
        PropertyType type,
        LeaseType lease,
        String bucket,
        int months) {
        return cached(
                "clusters:"
                + swLat
                + ":"
                + swLng
                + ":"
                + neLat
                + ":"
                + neLng
                + ":"
                + type
                + ":"
                + lease
                + ":"
                + bucket
                + ":"
                + months,
            ClusterResult.class);
    }

    public TransactionResult dongTransactions(
        String bjdCode,
        PropertyType type,
        LeaseType lease,
        int months,
        BigDecimal area,
        BigDecimal tolerance,
        String bucket,
        int page,
        int size) {
        return transactions(bjdCode, null, type, lease, months, area, tolerance, page, size);
    }

    public TransactionResult transactions(
        String bjdCode, String umdName, PropertyType type, LeaseType lease, int months,
        BigDecimal area, BigDecimal tolerance, int page, int size) {
        var rows = new ArrayList<RentCollectionService.TradeRow>();
        var types = type == PropertyType.ALL
            ? List.of(PropertyType.APARTMENT, PropertyType.OFFICETEL, PropertyType.MULTI_FAMILY, PropertyType.SINGLE_FAMILY)
            : List.of(type);
        // No partial-window statistics: every requested month/type must have a complete cache.
        for (var property : types) {
            for (int offset = 0; offset < months; offset++) {
                String payload = mapper.cached(RentCollectionService.key(
                    bjdCode.substring(0, 5), property, YearMonth.now().minusMonths(offset)));
                if (payload == null) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
                for (var row : json.readValue(payload, RentCollectionService.TradeRow[].class)) rows.add(row);
            }
        }
        // Market records expose the legal-dong name rather than its code. Resolve the code with Kakao Local.
        String dongName = umdName;
        if (dongName == null) {
            String payload = mapper.cached("legal-dong:" + bjdCode);
            if (payload == null) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            dongName = json.readTree(payload).path("umdName").asText();
        }
        final String selectedDong = dongName;
        var items = rows.stream()
            .filter(row -> selectedDong.equals(row.umdName()))
            .map(RentCollectionService.TradeRow::transaction)
            .filter(item -> lease == LeaseType.ALL || lease == item.leaseType())
            .filter(item -> area == null || item.areaM2().subtract(area).abs()
                .compareTo(area.multiply(tolerance == null ? BigDecimal.TEN : tolerance)
                    .divide(BigDecimal.valueOf(100))) <= 0)
            .sorted(Comparator.comparing(TransactionItem::dealDate).reversed().thenComparing(TransactionItem::id))
            .toList();
        var rents = items.stream().map(TransactionItem::monthlyRentManwon).sorted().toList();
        var deposits = items.stream().map(TransactionItem::depositManwon).sorted().toList();
        RentSummary summary = items.isEmpty() ? null : new RentSummary(
            rents.getFirst(), percentile(rents, .25), percentile(rents, .5),
            percentile(rents, .75), rents.getLast(), percentile(deposits, .5));
        return new TransactionResult(new Dong(bjdCode, bjdCode.substring(0, 5), bjdCode.substring(5),
            null, null, selectedDong), items.size() >= 5 ? "NORMAL" : "INSUFFICIENT", items.size(),
            summary, items.stream().skip((long) page * size).limit(size).toList(),
            page, size, items.size(), (long) (page + 1) * size < items.size());
    }

    private static Long percentile(List<Long> values, double fraction) {
        return values.get((int) Math.floor((values.size() - 1) * fraction));
    }

    private <T> T cached(String key, Class<T> type) {
        String value = mapper.cached(key);
        if (value == null) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        return json.readValue(value, type);
    }
}
