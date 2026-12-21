package com.youthhousing.housingsupport.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.youthhousing.housingsupport.domain.MatchState;
import com.youthhousing.housingsupport.persistence.HousingSupportMapper;
import com.youthhousing.housingsupport.persistence.SupportCatalogRow;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

class PolicyMatchingTest {
    @Test
    void unknownDoesNotBecomeEligibleAndFalseIsNotTreatedAsMissing() {
        var mapper = mock(HousingSupportMapper.class);
        var row =
                new SupportCatalogRow(
                        1L,
                        "POLICY",
                        5L,
                        "검증 정책",
                        "TEST",
                        null,
                        null,
                        "{\"policyId\":1,\"policyVersionId\":5,\"versionNo\":1,\"title\":\"검증"
                            + " 정책\",\"source\":\"TEST\",\"ruleChecks\":[]}",
                        "{}",
                        "{\"isHomeless\":[true]}");
        when(mapper.catalog("POLICY")).thenReturn(List.of(row));
        var service = new RuntimeHousingSupportService(mapper, JsonMapper.builder().build(), null, null, null);
        assertEquals(
                MatchState.REVIEW_REQUIRED,
                service.recommendPolicies(null, null, null, null, null, null, null, null, 0, 20)
                        .items()
                        .getFirst()
                        .matchState());
        assertEquals(
                MatchState.NOT_ELIGIBLE,
                service.recommendPolicies(null, null, null, null, null, null, false, null, 0, 20)
                        .items()
                        .getFirst()
                        .matchState());
        assertEquals(
                MatchState.LIKELY,
                service.recommendPolicies(null, null, null, null, null, null, true, null, 0, 20)
                        .items()
                        .getFirst()
                        .matchState());
    }
}
