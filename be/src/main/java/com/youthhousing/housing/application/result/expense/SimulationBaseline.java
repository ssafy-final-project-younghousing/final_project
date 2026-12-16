package com.youthhousing.housing.application.result.expense;

import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;

public record SimulationBaseline(
        ExpenseCommand input,
        long calculatedLoanPaymentWon,
        long totalMonthlyBurdenWon,
        long calculatedLoanPaymentManwon,
        long totalMonthlyBurdenManwon) {}
