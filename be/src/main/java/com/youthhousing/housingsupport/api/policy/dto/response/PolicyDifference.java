package com.youthhousing.housingsupport.api.policy.dto.response;

import com.youthhousing.housingsupport.domain.MatchState;
import java.util.List;

/** 지원 조건 변경 비교에서 정책 한 건의 변경 전·후 판정과 달라진 조건을 표시합니다. */
public record PolicyDifference(
    long policyId,
    long policyVersionId,
    String title,
    MatchState beforeState,
    MatchState afterState,
    String changeType,
    List<RuleDiff> ruleDiffs,
    String detailUrl) {}
