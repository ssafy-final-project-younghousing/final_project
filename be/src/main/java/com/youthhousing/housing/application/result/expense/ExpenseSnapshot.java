package com.youthhousing.housing.application.result.expense;

import com.youthhousing.housing.domain.expense.IncomeBand;
import com.youthhousing.housing.domain.expense.RepaymentType;

import java.math.BigDecimal;
import java.time.Instant;

public record ExpenseSnapshot(
        Long expenseAnalysisId,
        Long homeCardId,
        Long monthlyRentManwon,
        Long maintenanceFeeManwon,
        Long loanPrincipalManwon,
        BigDecimal loanAnnualRatePct,
        RepaymentType loanRepaymentType,
        Integer loanTermMonths,
        Long manualLoanPaymentManwon,
        IncomeBand incomeBand,
        long calculatedLoanPaymentWon,
        long totalMonthlyBurdenWon,
        long calculatedLoanPaymentManwon,
        long totalMonthlyBurdenManwon,
        Integer comparisonSampleCount,
        Long comparisonMedianRentManwon,
        boolean isStaleComparedToCard,
        Instant createdAt) {}
