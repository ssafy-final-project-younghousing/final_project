package com.youthhousing.housing.adapter.out.unavailable.expense;

import com.youthhousing.housing.application.exception.FeatureNotImplementedException;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.RateResult;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 설계 검토 전용 어댑터입니다. 데이터가 준비되지 않았음을 명시적으로 알립니다. */
@Component
@Profile("api-contract")
public final class UnavailableExpenseDataAdapter implements LoanRateReferencePort {
    @Override
    public RateResult jeonseLoanRates(
            String loanYm,
            PropertyType propertyType,
            String houseSubType,
            String ageBand,
            String jobCode) {
        throw new FeatureNotImplementedException("jeonseLoanRates");
    }
}
