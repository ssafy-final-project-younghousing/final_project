package com.youthhousing.housingsupport.api.dto.request;

import com.youthhousing.housingsupport.api.dto.response.Region;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(name = "HousingProfileRequest")
public record HousingProfileRequest(
        AgeBand ageBand,
        Integer birthYear,
        String regionSido,
        String regionSigungu,
        @Pattern(regexp = "[0-9]{10}") String bjdCode,
        @Size(max = 5) List<@Valid Region> preferredRegions,
        HouseholdType householdType,
        @Positive Integer householdSize,
        IncomeBand incomeBand,
        Boolean isHomeless) {}
