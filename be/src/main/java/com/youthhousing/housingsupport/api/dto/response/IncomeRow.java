package com.youthhousing.housingsupport.api.dto.response;

public record IncomeRow(
        int householdSize, long medianMonthlyWon, long pct50Won, long pct100Won, long pct150Won) {}
