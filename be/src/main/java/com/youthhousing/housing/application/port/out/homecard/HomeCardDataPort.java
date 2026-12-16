package com.youthhousing.housing.application.port.out.homecard;

import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.homecard.command.CreateHomeCardCommand;
import com.youthhousing.housing.application.port.in.homecard.command.HousingAnalysisCommand;
import com.youthhousing.housing.application.port.in.homecard.command.UpdateHomeCardCommand;
import com.youthhousing.housing.application.result.PageResult;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.homecard.ComparisonResult;
import com.youthhousing.housing.application.result.homecard.HomeChanged;
import com.youthhousing.housing.application.result.homecard.HomeDetail;
import com.youthhousing.housing.application.result.homecard.HomeItem;
import com.youthhousing.housing.application.result.homecard.HousingAnswer;

/** 애플리케이션이 필요로 하는 외부 데이터 접근 계약입니다. */
public interface HomeCardDataPort {
    PageResult<HomeItem> listHomes(Long userId, int page, int size);

    HomeDetail createHome(Long userId, String idempotencyKey, CreateHomeCardCommand request);

    HomeDetail getHome(Long userId, Long homeCardId);

    HomeChanged updateHome(Long userId, Long homeCardId, UpdateHomeCardCommand request);

    Void deleteHome(Long userId, Long homeCardId);

    ComparisonResult compareHome(Long userId, Long homeCardId, int months, int limit);

    PageResult<ExpenseSnapshot> expenseHistory(Long userId, Long homeCardId, int page, int size);

    ExpenseSnapshot saveExpense(
            Long userId, Long homeCardId, String idempotencyKey, ExpenseCommand request);

    HousingAnswer housingAnalysis(
            Long userId, Long homeCardId, String idempotencyKey, HousingAnalysisCommand request);
}
