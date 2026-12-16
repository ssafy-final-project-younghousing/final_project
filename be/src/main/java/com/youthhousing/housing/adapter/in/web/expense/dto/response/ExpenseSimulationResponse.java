package com.youthhousing.housing.adapter.in.web.expense.dto.response;

import com.youthhousing.housing.application.result.expense.ScenarioResult;
import com.youthhousing.housing.application.result.expense.SimulationBaseline;
import com.youthhousing.housing.application.result.expense.SimulationResult;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "ExpenseSimulationResponse")
public record ExpenseSimulationResponse(
        String calculationVersion, SimulationBaseline baseline, List<ScenarioResult> scenarios) {
    public static ExpenseSimulationResponse from(SimulationResult result) {
        return new ExpenseSimulationResponse(
                result.calculationVersion(), result.baseline(), result.scenarios());
    }
}
