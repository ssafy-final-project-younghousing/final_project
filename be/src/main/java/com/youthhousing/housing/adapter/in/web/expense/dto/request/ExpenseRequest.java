package com.youthhousing.housing.adapter.in.web.expense.dto.request;

import com.youthhousing.housing.domain.expense.IncomeBand;
import com.youthhousing.housing.domain.expense.RepaymentType;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@Schema(name = "ExpenseRequest")
public record ExpenseRequest(
        @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long monthlyRentManwon,
        @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long maintenanceFeeManwon,
        @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long loanPrincipalManwon,
        @NotNull @PositiveOrZero BigDecimal loanAnnualRatePct,
        @NotNull RepaymentType loanRepaymentType,
        @Positive Integer loanTermMonths,
        @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long manualLoanPaymentManwon,
        IncomeBand incomeBand) {
    @AssertTrue(message = "상환방식에 맞는 월 납입액과 기간을 입력하세요.")
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Schema(hidden = true)
    public boolean isRepaymentConfigurationValid() {
        if (loanRepaymentType == null) return true;
        return switch (loanRepaymentType) {
            case MANUAL -> manualLoanPaymentManwon != null;
            case EQUAL_P_I -> loanTermMonths != null && manualLoanPaymentManwon == null;
            case INTEREST_ONLY -> manualLoanPaymentManwon == null;
        };
    }

    public com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand toCommand() {
        return new com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand(
                monthlyRentManwon,
                maintenanceFeeManwon,
                loanPrincipalManwon,
                loanAnnualRatePct,
                loanRepaymentType,
                loanTermMonths,
                manualLoanPaymentManwon,
                incomeBand);
    }
}
