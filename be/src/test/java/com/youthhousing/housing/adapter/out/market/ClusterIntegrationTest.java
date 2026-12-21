package com.youthhousing.housing.adapter.out.market;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housing.adapter.out.persistence.CachedMarketAdapter;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.adapter.out.persistence.KakaoAddressAdapter;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.TransactionItem;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.startsWith;

class ClusterIntegrationTest {
    @Test
    void cachedDongsOutsideViewportReturnEmptyInsteadOfServerFailure() {
        var mapper = mock(HousingMapper.class);
        var service = new CachedMarketAdapter(mapper, JsonMapper.builder().build(),
            mock(KakaoAddressAdapter.class), mock(BuildingLedgerAdapter.class));
        when(mapper.dongCenters()).thenReturn(List.of("{\"centerLat\":37.48,\"centerLng\":126.95}"));
        var result = service.dongClusters(new BigDecimal("35.1"), new BigDecimal("129.0"),
            new BigDecimal("35.3"), new BigDecimal("129.2"), PropertyType.OFFICETEL, LeaseType.ALL, "ALL", 12);
        assertEquals(0, result.items().size());
        when(mapper.dongCenters()).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> service.dongClusters(new BigDecimal("35.1"), new BigDecimal("129.0"),
            new BigDecimal("35.3"), new BigDecimal("129.2"), PropertyType.OFFICETEL, LeaseType.ALL, "ALL", 12));
    }

    @Test
    void clustersKeepJeonseAndMonthlyRentSeparateAndRejectMissingMonths() {
        var mapper = mock(HousingMapper.class);
        var json = JsonMapper.builder().build();
        var service = new CachedMarketAdapter(mapper, json, mock(KakaoAddressAdapter.class), mock(BuildingLedgerAdapter.class));
        when(mapper.dongCenters()).thenReturn(List.of("{\"bjdCode\":\"1162010100\",\"umdName\":\"봉천동\",\"centerLat\":37.48,\"centerLng\":126.95}"));
        var rows = IntStream.rangeClosed(1, 7).mapToObj(i -> new RentCollectionService.TradeRow("봉천동",
            new TransactionItem(i, PropertyType.OFFICETEL, i > 5 ? LeaseType.JEONSE : LeaseType.MONTHLY_RENT,
                "테스트", null, BigDecimal.valueOf(24), "EXCLUSIVE_AREA", 2, LocalDate.now(),
                2000L, i > 5 ? 0L : (long) i * 10, null, null))).toList();
        when(mapper.cached(startsWith("rent-month:"))).thenReturn(json.writeValueAsString(rows));
        var result = service.dongClusters(new BigDecimal("37.4"), new BigDecimal("126.9"),
            new BigDecimal("37.6"), new BigDecimal("127.0"), PropertyType.OFFICETEL, LeaseType.ALL, "ALL", 1);
        var item = result.items().getFirst();
        assertEquals(7, item.txCount());
        assertNull(item.medianRentManwon());
        assertEquals(5, item.wolseSummary().txCount());
        assertEquals(30L, item.wolseSummary().medianRentManwon());
        assertEquals(2, item.jeonseSummary().txCount());
        when(mapper.cached(startsWith("rent-month:"))).thenReturn(null);
        var unavailable = assertThrows(BusinessException.class, () -> service.dongClusters(
            new BigDecimal("37.4"), new BigDecimal("126.9"), new BigDecimal("37.6"), new BigDecimal("127.0"),
            PropertyType.OFFICETEL, LeaseType.ALL, "ALL", 1));
        assertEquals(ErrorCode.SERVICE_UNAVAILABLE, unavailable.errorCode());
    }
}
