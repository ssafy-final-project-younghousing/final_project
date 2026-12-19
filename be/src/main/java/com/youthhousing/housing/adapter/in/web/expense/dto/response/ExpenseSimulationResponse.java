package com.youthhousing.housing.adapter.in.web.expense.dto.response;

import com.youthhousing.housing.application.result.expense.ScenarioResult;
import com.youthhousing.housing.application.result.expense.SimulationBaseline;
import com.youthhousing.housing.application.result.expense.SimulationResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 월 부담 시뮬레이터에서 현재 조건과 변경 시나리오의 계산 결과를 비교해 반환합니다. */
@Schema(name = "ExpenseSimulationResponse")
public record ExpenseSimulationResponse(
    String calculationVersion,
    SimulationBaseline baseline,
    List<ScenarioResult> scenarios) {

    public static ExpenseSimulationResponse from(SimulationResult result) {
        return new ExpenseSimulationResponse(
            result.calculationVersion(), result.baseline(), result.scenarios());
    }
}
