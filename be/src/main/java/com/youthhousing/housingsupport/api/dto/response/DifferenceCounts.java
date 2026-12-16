package com.youthhousing.housingsupport.api.dto.response;

public record DifferenceCounts(int newLikely, int lostLikely, int reviewRequired, int unchanged) {}
