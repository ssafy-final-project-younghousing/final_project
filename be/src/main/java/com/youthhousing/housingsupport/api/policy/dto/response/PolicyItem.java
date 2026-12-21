package com.youthhousing.housingsupport.api.policy.dto.response;

import com.youthhousing.housingsupport.domain.MatchState;
import java.time.Instant;
import java.util.List;

/** 정책 추천·검색 목록에서 정책 한 건의 요약과 조건별 적합성 판정을 표시합니다. */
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
