package com.youthhousing.housingsupport.api.dto.response;

import com.youthhousing.housingsupport.domain.MatchState;

import java.util.List;

public record PolicyDifference(
        long policyId,
        long policyVersionId,
        String title,
        MatchState beforeState,
        MatchState afterState,
        String changeType,
        List<RuleDiff> ruleDiffs,
        String detailUrl) {}
