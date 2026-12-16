package com.youthhousing.housing.application.port.out.expense;

import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.RateResult;

/** 애플리케이션이 필요로 하는 외부 데이터 접근 계약입니다. */
public interface LoanRateReferencePort {
    RateResult jeonseLoanRates(
            String loanYm,
            PropertyType propertyType,
            String houseSubType,
            String ageBand,
            String jobCode);
}
