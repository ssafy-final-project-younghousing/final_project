package com.youthhousing.housing.adapter.in.web.expense.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "ExpenseScenarioRequest")
public record ExpenseScenarioRequest(
        @NotBlank @Size(min = 1, max = 40) @Pattern(regexp = "[A-Za-z0-9-]+") String scenarioKey,
        @NotNull @Valid ExpenseRequest input) {
    public com.youthhousing.housing.application.port.in.expense.command.ExpenseScenarioCommand
            toCommand() {
        return new com.youthhousing.housing.application.port.in.expense.command
                .ExpenseScenarioCommand(scenarioKey, input == null ? null : input.toCommand());
    }
}
