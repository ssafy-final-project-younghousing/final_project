package com.youthhousing.housingsupport.api.reference.dto.response;

/** 소득 기준 안내에서 가구원 수별 기준 중위소득과 구간별 금액을 표시합니다. */
public record IncomeRow(
    int householdSize,
    long medianMonthlyWon,
    long pct50Won,
    long pct100Won,
    long pct150Won) {}
