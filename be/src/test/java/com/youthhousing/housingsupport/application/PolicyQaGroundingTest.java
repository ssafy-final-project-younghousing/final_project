package com.youthhousing.housingsupport.application;

import com.youthhousing.common.external.GmsResponsesClient;
import com.youthhousing.common.external.IdempotentAiResponse;
import com.youthhousing.common.external.AiResponseMapper;
import com.youthhousing.housingsupport.persistence.HousingSupportMapper;
import com.youthhousing.housingsupport.persistence.SupportCatalogRow;
import com.youthhousing.housingsupport.api.policy.dto.request.PolicyQuestionRequest;
import com.youthhousing.housingsupport.api.policy.dto.response.QaStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PolicyQaGroundingTest {
    @Test
    void generatedQuoteMustActuallyOccurInTheRequestedPolicyVersion() {
        var json = JsonMapper.builder().build();
        var mapper = mock(HousingSupportMapper.class);
        var ai = mock(GmsResponsesClient.class);
        var cache = new IdempotentAiResponse(mock(AiResponseMapper.class), json);
        var detail = """
            {"policyId":1,"policyVersionId":5,"versionNo":1,"title":"검증 정책",
             "detailUrl":"https://www.bokjiro.go.kr/",
             "blocks":{"targetText":"주거복지 정보를 확인하려는 청년을 대상으로 안내합니다."}}
            """;
        var row = new SupportCatalogRow(1L, "POLICY", 5L, "검증 정책", "TEST", null, null,
            "{}", detail, null);
        when(mapper.version("POLICY", 1L, 5L)).thenReturn(row);
        var service = new RuntimeHousingSupportService(mapper, json, ai, cache, null);
        when(ai.generate(anyString(), anyString())).thenReturn(json.readTree("""
            {"answer":"승인됩니다.","citations":[{"sectionLabel":"targetText","excerpt":"원문에 없는 거짓 인용문입니다."}]}
            """));
        var blocked = service.policyQuestion(1L, 1L, "wrong", new PolicyQuestionRequest(5L, "대상이 누구인가요?"));
        assertEquals(QaStatus.GUARDRAIL_BLOCKED, blocked.status());
        assertTrue(blocked.citations().isEmpty());
        when(ai.generate(anyString(), anyString())).thenReturn(json.readTree("""
            {"answer":"청년에게 주거복지 정보를 안내합니다.","citations":[{"sectionLabel":"targetText","excerpt":"주거복지 정보를 확인하려는 청년"}]}
            """));
        var valid = service.policyQuestion(1L, 1L, "valid", new PolicyQuestionRequest(5L, "대상이 누구인가요?"));
        assertEquals(QaStatus.SUCCEEDED, valid.status());
        assertEquals("https://www.bokjiro.go.kr/", valid.citations().getFirst().sourceUrl());
    }
}
