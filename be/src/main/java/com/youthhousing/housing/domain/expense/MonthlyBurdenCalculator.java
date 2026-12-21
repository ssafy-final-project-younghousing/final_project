package com.youthhousing.housing.domain.expense;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** 금액은 원 단위로 반올림하며 지원금은 계산에서 자동 차감하지 않습니다. */
public final class MonthlyBurdenCalculator {
    private MonthlyBurdenCalculator() {}

    public static long paymentWon(
        long principalManwon,
        BigDecimal annualRate,
        RepaymentType type,
        Integer months,
        Long manualManwon) {
        if (principalManwon < 0
            || annualRate == null
            || annualRate.signum() < 0
            || annualRate.compareTo(new BigDecimal("100")) > 0
            || type == null) {
            throw new IllegalArgumentException("대출 조건을 확인하세요.");
        }
        BigDecimal principal = BigDecimal.valueOf(principalManwon).multiply(BigDecimal.valueOf(10000));
        if (type == RepaymentType.MANUAL) {
            if (manualManwon == null || manualManwon < 0) {
                throw new IllegalArgumentException("월 납입액이 필요합니다.");
            }
            return Math.multiplyExact(manualManwon, 10000);
        }
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(1200), 20, RoundingMode.HALF_UP);
        if (type == RepaymentType.INTEREST_ONLY) {
            return principal.multiply(monthlyRate)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        }
        if (months == null || months < 1 || months > 600) {
            throw new IllegalArgumentException("대출 기간은 1~600개월입니다.");
        }
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 0, RoundingMode.HALF_UP)
                .longValueExact();
        }
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(months, MathContext.DECIMAL128);
        return principal
            .multiply(monthlyRate)
            .multiply(factor)
            .divide(factor.subtract(BigDecimal.ONE), 0, RoundingMode.HALF_UP)
            .longValueExact();
    }
}
