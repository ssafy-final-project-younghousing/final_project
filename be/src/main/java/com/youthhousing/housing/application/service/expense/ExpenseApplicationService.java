package com.youthhousing.housing.application.service.expense;

import com.youthhousing.housing.application.port.in.expense.ExpenseUseCase;
import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.expense.command.SimulateExpensesCommand;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.ScenarioResult;
import com.youthhousing.housing.application.result.expense.SimulationBaseline;
import com.youthhousing.housing.application.result.expense.SimulationResult;
import com.youthhousing.housing.domain.expense.MonthlyBurdenCalculator;

import java.time.Instant;
import java.util.HashSet;

public final class ExpenseApplicationService implements ExpenseUseCase {

    private final LoanRateReferencePort dataPort;

    public ExpenseApplicationService(LoanRateReferencePort dataPort) {
        this.dataPort = dataPort;
    }

    @Override
    public ExpenseSnapshot previewExpense(ExpenseCommand request) {
        long payment = MonthlyBurdenCalculator.paymentWon(
            request.loanPrincipalManwon(),
            request.loanAnnualRatePct(),
            request.loanRepaymentType(),
            request.loanTermMonths(),
            request.manualLoanPaymentManwon());
        if (request.monthlyRentManwon() < 0 || request.maintenanceFeeManwon() < 0) {
            throw new IllegalArgumentException("월세·관리비는 0 이상이어야 합니다.");
        }
        long total = Math.addExact(
            Math.multiplyExact(
                Math.addExact(
                    request.monthlyRentManwon(),
                    request.maintenanceFeeManwon()),
                10000),
            payment);
        return new ExpenseSnapshot(
            null,
            null,
            request.monthlyRentManwon(),
            request.maintenanceFeeManwon(),
            request.loanPrincipalManwon(),
            request.loanAnnualRatePct(),
            request.loanRepaymentType(),
            request.loanTermMonths(),
            request.manualLoanPaymentManwon(),
            request.incomeBand(),
            payment,
            total,
            payment / 10000,
            total / 10000,
            null,
            null,
            false,
            Instant.now());
    }

    @Override
    public SimulationResult simulateExpense(SimulateExpensesCommand request) {
        if (request.scenarios() == null
            || request.scenarios().isEmpty()
            || request.scenarios().size() > 5) {
            throw new IllegalArgumentException("시나리오는 1~5개입니다.");
        }
        var keys = new HashSet<String>();
        var baseline = previewExpense(request.baseline());
        var scenarios = request.scenarios().stream()
            .map(scenario -> {
                if (scenario.scenarioKey() == null || !keys.add(scenario.scenarioKey())) {
                    throw new IllegalArgumentException("시나리오 키는 중복될 수 없습니다.");
                }
                var value = previewExpense(scenario.input());
                long delta = value.totalMonthlyBurdenWon() - baseline.totalMonthlyBurdenWon();
                return new ScenarioResult(
                    scenario.scenarioKey(),
                    scenario.input(),
                    value.calculatedLoanPaymentWon(),
                    value.totalMonthlyBurdenWon(),
                    value.calculatedLoanPaymentManwon(),
                    value.totalMonthlyBurdenManwon(),
                    delta,
                    delta / 10000);
            })
            .toList();
        return new SimulationResult(
            "monthly-burden-v1",
            new SimulationBaseline(
                request.baseline(),
                baseline.calculatedLoanPaymentWon(),
                baseline.totalMonthlyBurdenWon(),
                baseline.calculatedLoanPaymentManwon(),
                baseline.totalMonthlyBurdenManwon()),
            scenarios);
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
