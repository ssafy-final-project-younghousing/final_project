package com.youthhousing.housing.adapter.in.web.homecard.dto.request;

import com.youthhousing.housing.adapter.in.web.RentalTypeRequest;
import com.youthhousing.housing.domain.HomePropertyType;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@Schema(name = "CreateHomeCardRequest")
public record CreateHomeCardRequest(
        String cardLabel,
        @NotBlank String addressText,
        @NotBlank @Pattern(regexp = "[0-9]{10}") String bjdCode,
        @NotBlank @Pattern(regexp = "[0-9]{5}") String sggCode,
        @NotBlank @Pattern(regexp = "[0-9]{5}") String bjdongCode,
        @Pattern(regexp = "[012]") String platGbCd,
        @Pattern(regexp = "[0-9][0-9]?[0-9]?[0-9]?") String bun,
        @Pattern(regexp = "[0-9][0-9]?[0-9]?[0-9]?") String ji,
        @NotBlank String umdName,
        @NotNull HomePropertyType propertyType,
        RentalTypeRequest leaseType,
        @NotNull @Positive BigDecimal areaM2,
        @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long depositManwon,
        @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long monthlyRentManwon,
        @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long maintenanceFeeManwon,
        @Positive Long buildingLedgerId) {
    public com.youthhousing.housing.application.port.in.homecard.command.CreateHomeCardCommand
            toCommand() {
        return new com.youthhousing.housing.application.port.in.homecard.command
                .CreateHomeCardCommand(
                cardLabel,
                addressText,
                bjdCode,
                sggCode,
                bjdongCode,
                platGbCd,
                bun,
                ji,
                umdName,
                propertyType,
                leaseType == null ? null : leaseType.toDomain(),
                areaM2,
                depositManwon,
                monthlyRentManwon,
                maintenanceFeeManwon,
                buildingLedgerId);
    }
}
