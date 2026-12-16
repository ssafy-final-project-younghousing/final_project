package com.youthhousing.housing.adapter.in.web.homecard.dto.request;

import com.youthhousing.housing.adapter.in.web.RentalTypeRequest;
import com.youthhousing.housing.domain.HomePropertyType;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@Schema(name = "UpdateHomeCardRequest")
public record UpdateHomeCardRequest(
        String cardLabel,
        HomePropertyType propertyType,
        RentalTypeRequest leaseType,
        @Positive BigDecimal areaM2,
        @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long depositManwon,
        @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long monthlyRentManwon,
        @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long maintenanceFeeManwon,
        @Positive Long buildingLedgerId) {
    public com.youthhousing.housing.application.port.in.homecard.command.UpdateHomeCardCommand
            toCommand() {
        return new com.youthhousing.housing.application.port.in.homecard.command
                .UpdateHomeCardCommand(
                cardLabel,
                propertyType,
                leaseType == null ? null : leaseType.toDomain(),
                areaM2,
                depositManwon,
                monthlyRentManwon,
                maintenanceFeeManwon,
                buildingLedgerId);
    }
}
