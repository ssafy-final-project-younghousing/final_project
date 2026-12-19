package com.youthhousing.housing.adapter.in.web.expense;

import com.youthhousing.housing.application.port.in.expense.ExpenseUseCase;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 검토용 HTTP 계약을 재사용하고 실제 유스케이스에 연결합니다. */
@RestController
@Profile("!api-contract")
public class ExpenseApiController extends ExpenseContractController {
    public ExpenseApiController(ExpenseUseCase useCase) {
        super(useCase);
    }
}
