package com.youthhousing.housing.application.port.in.expense.command;

import com.youthhousing.housing.domain.expense.IncomeBand;
import com.youthhousing.housing.domain.expense.RepaymentType;

import java.math.BigDecimal;

public record ExpenseCommand(
        Long monthlyRentManwon,
        Long maintenanceFeeManwon,
        Long loanPrincipalManwon,
        BigDecimal loanAnnualRatePct,
        RepaymentType loanRepaymentType,
        Integer loanTermMonths,
        Long manualLoanPaymentManwon,
        IncomeBand incomeBand) {}
