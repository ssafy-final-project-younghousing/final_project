package com.youthhousing.housing.application.port.in.expense.command;


public record ExpenseScenarioCommand(
    String scenarioKey,
    ExpenseCommand input) {}
