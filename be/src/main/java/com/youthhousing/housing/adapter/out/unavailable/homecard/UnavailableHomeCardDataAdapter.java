package com.youthhousing.housing.adapter.out.unavailable.homecard;

import com.youthhousing.housing.application.exception.FeatureNotImplementedException;
import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.homecard.command.CreateHomeCardCommand;
import com.youthhousing.housing.application.port.in.homecard.command.HousingAnalysisCommand;
import com.youthhousing.housing.application.port.in.homecard.command.UpdateHomeCardCommand;
import com.youthhousing.housing.application.port.out.homecard.HomeCardDataPort;
import com.youthhousing.housing.application.result.PageResult;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.homecard.ComparisonResult;
import com.youthhousing.housing.application.result.homecard.HomeChanged;
import com.youthhousing.housing.application.result.homecard.HomeDetail;
import com.youthhousing.housing.application.result.homecard.HomeItem;
import com.youthhousing.housing.application.result.homecard.HousingAnswer;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 설계 검토 전용 어댑터입니다. 데이터가 준비되지 않았음을 명시적으로 알립니다. */
@Component
@Profile("api-contract")
public final class UnavailableHomeCardDataAdapter implements HomeCardDataPort {
    @Override
    public PageResult<HomeItem> listHomes(Long userId, int page, int size) {
        throw new FeatureNotImplementedException("listHomes");
    }

    @Override
    public HomeDetail createHome(
            Long userId, String idempotencyKey, CreateHomeCardCommand request) {
        throw new FeatureNotImplementedException("createHome");
    }

    @Override
    public HomeDetail getHome(Long userId, Long homeCardId) {
        throw new FeatureNotImplementedException("getHome");
    }

    @Override
    public HomeChanged updateHome(Long userId, Long homeCardId, UpdateHomeCardCommand request) {
        throw new FeatureNotImplementedException("updateHome");
    }

    @Override
    public Void deleteHome(Long userId, Long homeCardId) {
        throw new FeatureNotImplementedException("deleteHome");
    }

    @Override
    public ComparisonResult compareHome(Long userId, Long homeCardId, int months, int limit) {
        throw new FeatureNotImplementedException("compareHome");
    }

    @Override
    public PageResult<ExpenseSnapshot> expenseHistory(
            Long userId, Long homeCardId, int page, int size) {
        throw new FeatureNotImplementedException("expenseHistory");
    }

    @Override
    public ExpenseSnapshot saveExpense(
            Long userId, Long homeCardId, String idempotencyKey, ExpenseCommand request) {
        throw new FeatureNotImplementedException("saveExpense");
    }

    @Override
    public HousingAnswer housingAnalysis(
            Long userId, Long homeCardId, String idempotencyKey, HousingAnalysisCommand request) {
        throw new FeatureNotImplementedException("housingAnalysis");
    }
}
