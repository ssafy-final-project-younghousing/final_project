package com.youthhousing.housing.adapter.out.market;

import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import java.time.YearMonth;
import tools.jackson.databind.json.JsonMapper;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.query.LeaseType;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class RentCollectionServiceTest {
    @Test
    void incompleteProviderPagesNeverReplaceExistingCache() {
        var client = mock(PublicDataClient.class);
        var mapper = mock(HousingMapper.class);
        var service = new RentCollectionService(client, mapper, JsonMapper.builder().build(),
            mock(GeocodingPort.class));
        when(client.get(anyString(), anyMap()))
            .thenReturn("<response><resultCode>000</resultCode><totalCount>2</totalCount></response>");
        assertThrows(IllegalStateException.class,
            () -> service.collect("11620", PropertyType.APARTMENT, YearMonth.of(2026, 12)));
        verifyNoInteractions(mapper);
    }

    @Test
    void confirmedEmptyMonthIsCachedAsEmptyRatherThanMissing() {
        var client = mock(PublicDataClient.class);
        var mapper = mock(HousingMapper.class);
        var service = new RentCollectionService(client, mapper, JsonMapper.builder().build(),
            mock(GeocodingPort.class));
        when(client.get(anyString(), anyMap()))
            .thenReturn("<response><resultCode>000</resultCode><totalCount>0</totalCount></response>");
        assertEquals(0, service.collect("11620", PropertyType.APARTMENT, YearMonth.of(2026, 12)));
        verify(mapper).cache(eq("rent-month:11620:APARTMENT:2026-12"),
            eq("[]"), anyString());
    }

    @Test
    void publicAmountsDatesAndAreaAreNormalizedWithoutInventingFields() {
        var document = PublicDataClient.xml("""
            <response><header><resultCode>000</resultCode></header><body><item>
            <umdNm>봉천동</umdNm><offiNm>검증용 주택</offiNm><deposit>3,000</deposit>
            <monthlyRent>0</monthlyRent><excluUseAr>24.50</excluUseAr><floor>3</floor>
            <dealYear>2026</dealYear><dealMonth>1</dealMonth><dealDay>2</dealDay>
            </item></body></response>
            """);
        var row = RentCollectionService.parse(PublicDataClient.elements(document, "item").getFirst(),
            PropertyType.OFFICETEL, "11620");
        assertEquals("봉천동", row.umdName());
        assertEquals(3000L, row.transaction().depositManwon());
        assertEquals(LeaseType.JEONSE, row.transaction().leaseType());
        assertEquals(new BigDecimal("24.50"), row.transaction().areaM2());
        assertEquals("2026-01-02", row.transaction().dealDate().toString());
        assertTrue(row.transaction().id() <= 9007199254740991L);
    }

    @Test
    void providerErrorAndExternalEntitiesAreRejected() {
        assertThrows(RuntimeException.class, () -> PublicDataClient.xml(
            "<response><resultCode>30</resultCode></response>"));
        assertThrows(RuntimeException.class, () -> PublicDataClient.xml(
            "<!DOCTYPE x [<!ENTITY secret SYSTEM 'file:///etc/passwd'>]><x>&secret;</x>"));
    }
}
