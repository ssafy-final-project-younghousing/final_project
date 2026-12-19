package com.youthhousing.housing.adapter.out.market;

import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.expense.HfLoanRateAdapter;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.RateStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.util.List;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyMap;

class ReferenceAdapterTest {
    @Test
    void hfPermissionFailureIsUnavailableRatherThanAnExampleRate() {
        var client = mock(PublicDataClient.class);
        when(client.get(anyString(), anyMap())).thenThrow(new BusinessException(ErrorCode.SERVICE_UNAVAILABLE));
        var adapter = new HfLoanRateAdapter(client, mock(HousingMapper.class), JsonMapper.builder().build());
        var result = adapter.jeonseLoanRates("L3M", PropertyType.OFFICETEL, null, "AGE_19_34", null);
        assertEquals(RateStatus.UNAVAILABLE, result.status());
        assertEquals(0, result.items().size());
        assertEquals(1, result.omittedFilters().size());
        assertThrows(IllegalArgumentException.class,
            () -> adapter.jeonseLoanRates("999999", null, null, null, null));
        assertEquals(List.of("01", "05"), HfLoanRateAdapter.codes(PropertyType.MULTI_FAMILY, null));
    }

    @Test
    void buildingParcelNormalizationAndMissingFieldsStayExplicit() {
        assertEquals("0868", BuildingLedgerAdapter.parcel("868"));
        assertThrows(IllegalArgumentException.class, () -> BuildingLedgerAdapter.parcel("868-25"));
        var doc = PublicDataClient.xml("""
            <response><resultCode>00</resultCode><item><bldNm>검증 건물</bldNm>
            <grndFlrCnt>15</grndFlrCnt><ugrndFlrCnt>2</ugrndFlrCnt><hhldCnt>0</hhldCnt>
            <totArea>4415.305</totArea></item></response>
            """);
        var result = BuildingLedgerAdapter.parse(PublicDataClient.elements(doc, "item").getFirst());
        assertEquals(15, result.groundFloors());
        assertEquals(0, result.householdCnt());
        assertFalse(result.isViolationChecked());
    }
    @Test
    void hfAnnualPercentageAndSampleCountArePreservedAndInconsistentBoundsRejected() {
        String xml = """
            <response><resultCode>00</resultCode><item><bankNm>검증 은행</bankNm>
            <avgLoanRat>3.2</avgLoanRat><avgLoanRat2>3.1</avgLoanRat2>
            <minLoanRat>2.5</minLoanRat><maxLoanRat>3.9</maxLoanRat><cnt>1,234</cnt>
            </item></response>
            """;
        var doc = PublicDataClient.xml(xml);
        var rate = HfLoanRateAdapter.parse(PublicDataClient.elements(doc, "item").getFirst(), "10");
        assertEquals(new BigDecimal("3.2"), rate.avgAnnualRatePct());
        assertEquals(1234, rate.sampleCount());
        var invalid = PublicDataClient.xml(xml.replace("<avgLoanRat>3.2", "<avgLoanRat>4.2"));
        assertThrows(IllegalStateException.class,
            () -> HfLoanRateAdapter.parse(PublicDataClient.elements(invalid, "item").getFirst(), "10"));
    }

}
