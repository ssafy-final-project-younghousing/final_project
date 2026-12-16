package com.youthhousing.housing.application.service.expense;

import com.youthhousing.housing.application.exception.FeatureNotImplementedException;
import com.youthhousing.housing.application.port.in.expense.ExpenseUseCase;
import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.expense.command.SimulateExpensesCommand;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.SimulationResult;

public final class ExpenseApplicationService implements ExpenseUseCase {
    private final LoanRateReferencePort dataPort;

    public ExpenseApplicationService(LoanRateReferencePort dataPort) {
        this.dataPort = dataPort;
    }

    @Override
    public ExpenseSnapshot previewExpense(ExpenseCommand request) {
        throw new FeatureNotImplementedException("previewExpense");
    }

    @Override
    public SimulationResult simulateExpense(SimulateExpensesCommand request) {
        throw new FeatureNotImplementedException("simulateExpense");
    }

    @Override
    public RateResult jeonseLoanRates(
            String loanYm,
            PropertyType propertyType,
            String houseSubType,
            String ageBand,
            String jobCode) {
        return dataPort.jeonseLoanRates(loanYm, propertyType, houseSubType, ageBand, jobCode);
    }
}
