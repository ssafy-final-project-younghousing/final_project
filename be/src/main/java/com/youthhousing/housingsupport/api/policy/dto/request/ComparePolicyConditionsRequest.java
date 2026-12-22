package com.youthhousing.housingsupport.api.policy.dto.request;

import com.youthhousing.housingsupport.api.profile.dto.request.HousingProfileChangesRequest;
import com.youthhousing.housingsupport.api.profile.dto.request.HousingProfileRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(name = "ComparePolicyConditionsRequest")
public record ComparePolicyConditionsRequest(
    @NotNull @Valid HousingProfileRequest baseline,
    @NotNull @Valid HousingProfileChangesRequest changes,
    String expectedComparisonBasisHash,
    @PositiveOrZero Integer page,
    @Min(1) @Max(50) Integer size) {}
