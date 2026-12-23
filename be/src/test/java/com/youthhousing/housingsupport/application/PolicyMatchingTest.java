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

    @Test
    void ranksBeforePagingWithoutInventingEligibility() {
        var mapper = mock(HousingSupportMapper.class);
        when(mapper.catalog("POLICY")).thenReturn(List.of(
            policy(1, "일반 지원", null), policy(2, "청년 월세", null),
            policy(3, "신혼부부 지원", null), policy(4, "청년 주택", "{\"isHomeless\":[false]}")));
        var service = new RuntimeHousingSupportService(mapper, JsonMapper.builder().build(), null, null, null);
        var regional = service.recommendPolicies(null, "대전", null, null, null, null, null, null, 0, 1);
        assertEquals(1L, regional.items().getFirst().policyId());
        var youth = service.recommendPolicies(com.youthhousing.housingsupport.domain.AgeBand.AGE_19_34,
            "대전", null, null, null, null, true, null, 0, 4);
        var first = youth.items().getFirst();
        assertEquals(2L, first.policyId());
        assertEquals(List.of("청년"), first.matchedTopics());
        assertEquals(MatchState.REVIEW_REQUIRED, first.matchState());
        assertEquals(MatchState.NOT_ELIGIBLE, youth.items().getLast().matchState());
        var couple = service.recommendPolicies(null, "대전", null,
            com.youthhousing.housingsupport.domain.HouseholdType.NEWLYWED, 2, null, null, null, 0, 1);
        assertEquals(3L, couple.items().getFirst().policyId());
    }

    private SupportCatalogRow policy(long id, String title, String rules) {
        return new SupportCatalogRow(id, "POLICY", id, title, "TEST", null, null,
            """
            {"policyId":%d,"policyVersionId":%d,"versionNo":1,"title":"%s","source":"TEST","ruleChecks":[]}
            """.formatted(id, id, title), "{}", rules);
    }
}
