package com.youthhousing.housing.adapter.in.web.homecard.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(name = "HousingAnalysisRequest")
public record HousingAnalysisRequest(
        @Positive Long expenseAnalysisId, @Size(min = 2, max = 500) String focusQuestion) {
    public com.youthhousing.housing.application.port.in.homecard.command.HousingAnalysisCommand
            toCommand() {
        return new com.youthhousing.housing.application.port.in.homecard.command
                .HousingAnalysisCommand(expenseAnalysisId, focusQuestion);
    }
}
