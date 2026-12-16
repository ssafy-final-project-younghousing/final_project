package com.youthhousing.housingsupport.api.dto.response;

import com.youthhousing.housingsupport.domain.MatchState;

import java.time.Instant;
import java.util.List;

public record PolicyItem(
        long policyId,
        long policyVersionId,
        int versionNo,
        String title,
        String source,
        String regionSido,
        String regionSigungu,
        String deptName,
        String supportCycle,
        String provisionType,
        String onlineApplyYn,
        String summarySnippet,
        MatchState matchState,
        List<RuleCheck> ruleChecks,
        String detailUrl,
        String effectiveStartYmd,
        String effectiveEndYmd,
        Instant lastCheckedAt) {}
