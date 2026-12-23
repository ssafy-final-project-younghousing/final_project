package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.adapter.out.market.RentCollectionService.TradeRow;
import com.youthhousing.housing.application.query.PropertyType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class NearbyTradesTest {
    private TradeRow row(String dong, String parcel, int day, int rent) {
        return row(dong, parcel, day, rent, "80.602");
    }

    @Test
    void keepsLatestForEachDistinctArea() {
        var rows = new TradeRow[] {
            row("태평동", "407", 1, 45), row("태평동", "407", 8, 50, "80.6020"),
            row("태평동", "407", 2, 38, "59.9")
        };
        var latest = NearbyTrades.latest(rows, "태평동", "407");
        assertEquals(2, latest.size());
        assertEquals(50L, latest.getFirst().monthlyRentManwon());
        assertEquals(38L, latest.getLast().monthlyRentManwon());
    }

    private TradeRow row(String dong, String parcel, int day, int rent, String area) {
        String xml = """
            <item><resultCode>000</resultCode><umdNm>%s</umdNm><jibun>%s</jibun><aptNm>삼부2</aptNm>
            <excluUseAr>%s</excluUseAr><dealYear>2026</dealYear><dealMonth>12</dealMonth>
            <dealDay>%d</dealDay><deposit>19,000</deposit><monthlyRent>%d</monthlyRent></item>
            """.formatted(dong, parcel, area, day, rent);
        return RentCollectionService.parse(PublicDataClient.xml(xml).getDocumentElement(),
            PropertyType.APARTMENT, "30140");
    }

    @Test
    void matchesExactParcelAndDongAndKeepsLatestOfEachLeaseType() {
        var rows = new TradeRow[] {
            row("태평동", "407", 3, 0), row("태평동", "407-1", 20, 0),
            row("다른동", "407", 21, 0), row("태평동", "407", 14, 0),
            row("태평동", "407", 9, 45)
        };
        var latest = NearbyTrades.latest(rows, "태평동", "407");
        assertEquals(2, latest.size());
        assertEquals(14, latest.getFirst().dealDate().getDayOfMonth());
        assertEquals(45L, latest.getLast().monthlyRentManwon());
    }
}
