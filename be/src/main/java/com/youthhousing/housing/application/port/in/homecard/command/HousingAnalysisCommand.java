package com.youthhousing.housing.application.port.in.homecard.command;

public record HousingAnalysisCommand(
    Long expenseAnalysisId,
    String focusQuestion) {}
