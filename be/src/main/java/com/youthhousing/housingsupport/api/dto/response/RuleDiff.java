package com.youthhousing.housingsupport.api.dto.response;

public record RuleDiff(String ruleKey, String before, String after, String evidenceExcerpt) {}
