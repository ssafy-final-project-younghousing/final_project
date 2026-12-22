package com.youthhousing.housing.application.result.homecard;

import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.market.BuildingView;

public record HomeDetail(
    HomeItem card,
    BuildingView buildingSummary,
    ExpenseSnapshot latestExpenseSummary) {}
