package com.youthhousing.housing.config;

import com.youthhousing.housing.application.port.in.expense.ExpenseUseCase;
import com.youthhousing.housing.application.port.in.homecard.HomeCardUseCase;
import com.youthhousing.housing.application.port.in.market.GeocodingUseCase;
import com.youthhousing.housing.application.port.in.market.HexClusterUseCase;
import com.youthhousing.housing.application.port.in.market.MarketUseCase;
import com.youthhousing.housing.application.port.out.expense.LoanRateReferencePort;
import com.youthhousing.housing.application.port.out.homecard.HomeCardDataPort;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.port.out.market.HexClusterPort;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.service.expense.ExpenseApplicationService;
import com.youthhousing.housing.application.service.homecard.HomeCardApplicationService;
import com.youthhousing.housing.application.service.market.GeocodingApplicationService;
import com.youthhousing.housing.application.service.market.HexClusterApplicationService;
import com.youthhousing.housing.application.service.market.MarketApplicationService;
import com.youthhousing.housing.application.port.in.market.NearbyPlacesUseCase;
import com.youthhousing.housing.application.port.out.market.NearbyPlacesPort;
import com.youthhousing.housing.application.service.market.NearbyPlacesApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!api-contract")
public class HousingRuntimeConfig {
    @Bean
    NearbyPlacesUseCase nearbyPlacesUseCase(
        NearbyPlacesPort port) {
        return new NearbyPlacesApplicationService(port);
    }

    @Bean
    ExpenseUseCase expenseUseCase(LoanRateReferencePort rates) {
        return new ExpenseApplicationService(rates);
    }

    @Bean
    HomeCardUseCase homeCardUseCase(HomeCardDataPort port) {
        return new HomeCardApplicationService(port);
    }

    @Bean
    MarketUseCase marketUseCase(MarketDataPort port) {
        return new MarketApplicationService(port);
    }

    @Bean
    HexClusterUseCase hexClusterUseCase(HexClusterPort port) {
        return new HexClusterApplicationService(port);
    }

    @Bean
    GeocodingUseCase geocodingUseCase(
        GeocodingPort port) {
        return new GeocodingApplicationService(
            port);
    }
}
