package com.youthhousing.housing.domain.expense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

class MonthlyBurdenCalculatorTest {
    @Test
    void interestOnlyHasExactWonPrecision() {
        assertEquals(
                50000,
                MonthlyBurdenCalculator.paymentWon(
                        1500, new BigDecimal("4"), RepaymentType.INTEREST_ONLY, null, null));
        assertEquals(
                37500,
                MonthlyBurdenCalculator.paymentWon(
                        1500, new BigDecimal("3"), RepaymentType.INTEREST_ONLY, null, null));
    }

    @Test
    void equalRepaymentHandlesZeroInterestWithoutDivisionByZero() {
        assertEquals(
                833333,
                MonthlyBurdenCalculator.paymentWon(
                        1000, BigDecimal.ZERO, RepaymentType.EQUAL_P_I, 12, null));
    }

    @Test
    void equalRepaymentAmortizesPrincipal() {
        assertEquals(
                856075,
                MonthlyBurdenCalculator.paymentWon(
                        1000, new BigDecimal("5"), RepaymentType.EQUAL_P_I, 12, null));
    }

    @Test
    void manualPaymentConvertsManwonToWon() {
        assertEquals(
                530000,
                MonthlyBurdenCalculator.paymentWon(
                        1000, BigDecimal.ZERO, RepaymentType.MANUAL, null, 53L));
    }

    @Test
    void rejectsInvalidRatesAndTerms() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MonthlyBurdenCalculator.paymentWon(
                                1000,
                                new BigDecimal("101"),
                                RepaymentType.INTEREST_ONLY,
                                null,
                                null));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        MonthlyBurdenCalculator.paymentWon(
                                1000, BigDecimal.ZERO, RepaymentType.EQUAL_P_I, 0, null));
    }
}
