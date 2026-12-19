package com.youthhousing.housing.adapter.in.web.market;

import com.youthhousing.housing.application.port.in.market.MarketUseCase;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 검토용 HTTP 계약을 재사용하고 실제 유스케이스에 연결합니다. */
@RestController
@Profile("!api-contract")
public class MarketApiController extends MarketContractController {
    public MarketApiController(MarketUseCase useCase) {
        super(useCase);
    }
}
