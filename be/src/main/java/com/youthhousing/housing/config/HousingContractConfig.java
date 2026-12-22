package com.youthhousing.housing.config;

import com.youthhousing.housing.application.exception.FeatureNotImplementedException;
import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.expense.command.SimulateExpensesCommand;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.expense.RateResult;
import com.youthhousing.housing.application.result.expense.SimulationResult;

import com.youthhousing.housing.adapter.out.unavailable.expense.UnavailableExpenseDataAdapter;
import com.youthhousing.housing.adapter.out.unavailable.homecard.UnavailableHomeCardDataAdapter;
import com.youthhousing.housing.adapter.out.unavailable.market.UnavailableMarketDataAdapter;
import com.youthhousing.housing.application.port.in.expense.ExpenseUseCase;
import com.youthhousing.housing.application.port.in.homecard.HomeCardUseCase;
import com.youthhousing.housing.application.port.in.market.MarketUseCase;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.port.out.homecard.HomeCardDataPort;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.service.homecard.HomeCardApplicationService;
import com.youthhousing.housing.application.service.market.MarketApplicationService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

/** 설계 프로필의 입력 포트·애플리케이션·출력 어댑터를 연결합니다. */
@Configuration
@Profile("api-contract")
@Import({
        UnavailableMarketDataAdapter.class,
        UnavailableHomeCardDataAdapter.class,
        UnavailableExpenseDataAdapter.class
})
public class HousingContractConfig {

    @Bean
    MarketUseCase marketUseCase(MarketDataPort dataPort) {
        return new MarketApplicationService(dataPort);
    }

    @Bean
    HomeCardUseCase homecardUseCase(HomeCardDataPort dataPort) {
        return new HomeCardApplicationService(dataPort);
    }

    @Bean
    ExpenseUseCase expenseUseCase(LoanRateReferencePort dataPort) {
        return new ExpenseUseCase() {
            public ExpenseSnapshot
            previewExpense(
                ExpenseCommand
                request) {
                throw new FeatureNotImplementedException("previewExpense");
            }

            public SimulationResult
            simulateExpense(
                SimulateExpensesCommand
                request) {
                throw new FeatureNotImplementedException("simulateExpense");
            }

            public RateResult jeonseLoanRates(
                String ym,
                PropertyType property,
                String sub,
                String age,
                String job) {
                return dataPort.jeonseLoanRates(ym, property, sub, age, job);
            }
        };
    }
}
