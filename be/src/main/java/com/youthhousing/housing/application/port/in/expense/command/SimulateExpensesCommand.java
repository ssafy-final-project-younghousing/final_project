package com.youthhousing.housing.application.port.in.expense.command;

import java.util.List;

public record SimulateExpensesCommand(
    ExpenseCommand baseline,
    List<ExpenseScenarioCommand> scenarios) {}
