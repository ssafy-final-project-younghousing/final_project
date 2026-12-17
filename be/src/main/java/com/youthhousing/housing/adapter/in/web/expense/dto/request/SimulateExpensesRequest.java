package com.youthhousing.housing.adapter.in.web.expense.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.youthhousing.housing.application.port.in.expense.command.SimulateExpensesCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;

@Schema(name = "SimulateExpensesRequest")
public record SimulateExpensesRequest(
    @NotNull @Valid ExpenseRequest baseline,
    @NotNull @Size(min = 1, max = 5) List<@Valid ExpenseScenarioRequest> scenarios) {
    @AssertTrue(message = "scenarioKey는 요청 안에서 중복될 수 없습니다.")
    @JsonIgnore
    @Schema(hidden = true)
    public boolean isScenarioKeysUnique() {
        return scenarios == null
            || scenarios.stream()
                .filter(Objects::nonNull)
                .map(ExpenseScenarioRequest::scenarioKey)
                .distinct()
                .count() == scenarios.size();
    }

    public SimulateExpensesCommand toCommand() {
        return new SimulateExpensesCommand(
            baseline == null ? null : baseline.toCommand(),
            scenarios == null
                ? null
                : scenarios.stream().map(ExpenseScenarioRequest::toCommand).toList());
    }
}
