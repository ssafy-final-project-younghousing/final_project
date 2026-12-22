package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.domain.expense.IncomeBand;
import com.youthhousing.housing.domain.expense.RepaymentType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

/** 관심 주택의 월 부담 계산 저장 후 저장된 분석 결과와 계산 조건을 반환합니다. */
@Schema(name = "ExpenseAnalysisResponse")
public record ExpenseAnalysisResponse(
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
    Instant createdAt) {

    public static ExpenseAnalysisResponse from(ExpenseSnapshot result) {
        return new ExpenseAnalysisResponse(
            result.expenseAnalysisId(),
            result.homeCardId(),
            result.monthlyRentManwon(),
            result.maintenanceFeeManwon(),
            result.loanPrincipalManwon(),
            result.loanAnnualRatePct(),
            result.loanRepaymentType(),
            result.loanTermMonths(),
            result.manualLoanPaymentManwon(),
            result.incomeBand(),
            result.calculatedLoanPaymentWon(),
            result.totalMonthlyBurdenWon(),
            result.calculatedLoanPaymentManwon(),
            result.totalMonthlyBurdenManwon(),
            result.comparisonSampleCount(),
            result.comparisonMedianRentManwon(),
            result.isStaleComparedToCard(),
            result.createdAt());
    }
}
