package com.youthhousing.housing.application.service.homecard;

import com.youthhousing.housing.application.port.in.expense.command.ExpenseCommand;
import com.youthhousing.housing.application.port.in.homecard.HomeCardUseCase;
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

public final class HomeCardApplicationService implements HomeCardUseCase {
    private final HomeCardDataPort dataPort;

    public HomeCardApplicationService(HomeCardDataPort dataPort) {
        this.dataPort = dataPort;
    }

    @Override
    public PageResult<HomeItem> listHomes(Long userId, int page, int size) {
        return dataPort.listHomes(userId, page, size);
    }

    @Override
    public HomeDetail createHome(
            Long userId, String idempotencyKey, CreateHomeCardCommand request) {
        return dataPort.createHome(userId, idempotencyKey, request);
    }

    @Override
    public HomeDetail getHome(Long userId, Long homeCardId) {
        return dataPort.getHome(userId, homeCardId);
    }

    @Override
    public HomeChanged updateHome(Long userId, Long homeCardId, UpdateHomeCardCommand request) {
        return dataPort.updateHome(userId, homeCardId, request);
    }

    @Override
    public Void deleteHome(Long userId, Long homeCardId) {
        return dataPort.deleteHome(userId, homeCardId);
    }

    @Override
    public ComparisonResult compareHome(Long userId, Long homeCardId, int months, int limit) {
        return dataPort.compareHome(userId, homeCardId, months, limit);
    }

    @Override
    public PageResult<ExpenseSnapshot> expenseHistory(
            Long userId, Long homeCardId, int page, int size) {
        return dataPort.expenseHistory(userId, homeCardId, page, size);
    }

    @Override
    public ExpenseSnapshot saveExpense(
            Long userId, Long homeCardId, String idempotencyKey, ExpenseCommand request) {
        return dataPort.saveExpense(userId, homeCardId, idempotencyKey, request);
    }

    @Override
    public HousingAnswer housingAnalysis(
            Long userId, Long homeCardId, String idempotencyKey, HousingAnalysisCommand request) {
        return dataPort.housingAnalysis(userId, homeCardId, idempotencyKey, request);
    }
}
