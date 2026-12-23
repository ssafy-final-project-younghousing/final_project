package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.adapter.out.market.RentCollectionService.TradeRow;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.NearbyPlaces;
import com.youthhousing.housing.application.result.market.TransactionItem;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!api-contract")
class NearbyTrades {
    private final KakaoAddressAdapter addresses;
    private final RentCollectionService rents;

    NearbyTrades(KakaoAddressAdapter addresses, RentCollectionService rents) {
        this.addresses = addresses;
        this.rents = rents;
    }

    NearbyPlaces enrich(NearbyPlaces nearby) {
        var type = "APT".equals(nearby.category()) ? PropertyType.APARTMENT : PropertyType.OFFICETEL;
        var month = YearMonth.now(ZoneId.of("Asia/Seoul"));
        var districts = new HashMap<String, String>();
        var rows = new HashMap<String, TradeRow[]>();
        var result = new ArrayList<NearbyPlaces.Place>();
        for (var place : nearby.items()) {
            String address = place.address();
            int split = address.lastIndexOf(' ');
            if (split < 0 || !address.substring(split + 1).matches("[0-9]+(-[0-9]+)?")) {
                result.add(place);
                continue;
            }
            String dong = address.substring(0, split);
            try {
                if (!districts.containsKey(dong)) districts.put(dong, addresses.districtCode(dong));
                String code = districts.get(dong);
                if (code == null) {
                    result.add(place);
                    continue;
                }
                if (!rows.containsKey(code)) {
                    rows.put(code, null);
                    rows.put(code, rents.mapRows(code, type, month));
                }
                if (rows.get(code) == null) {
                    result.add(place);
                    continue;
                }
                var matches = latest(rows.get(code), dong.substring(dong.lastIndexOf(' ') + 1), address.substring(split + 1));
                result.add(new NearbyPlaces.Place(place.id(), place.name(), address, place.latitude(),
                    place.longitude(), place.distanceMeters(), place.sourceUrl(), matches));
            } catch (RuntimeException unavailable) {
                // Keep the searchable place when the public transaction provider is unavailable.
                result.add(place);
            }
        }
        return new NearbyPlaces(nearby.category(), result, nearby.hasMore(), nearby.source());
    }

    static List<TransactionItem> latest(TradeRow[] rows, String dong, String parcel) {
        var seen = new HashSet<>();
        return Arrays.stream(rows)
            .filter(row -> dong.equals(row.umdName()) && parcel.equals(row.parcel()))
            .map(TradeRow::transaction)
            .sorted(Comparator.comparing(TransactionItem::dealDate).reversed().thenComparing(TransactionItem::id))
            .filter(item -> seen.add(List.of(item.leaseType(), item.areaM2().stripTrailingZeros()))).toList();
    }
}
