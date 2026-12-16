package com.youthhousing.housing.application.port.in.expense;

import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.expense.command.SimulateExpensesCommand;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.SimulationResult;

public interface ExpenseUseCase {
    ExpenseSnapshot previewExpense(ExpenseCommand request);

    SimulationResult simulateExpense(SimulateExpensesCommand request);

    RateResult jeonseLoanRates(
            String loanYm,
            PropertyType propertyType,
            String houseSubType,
            String ageBand,
            String jobCode);
}
