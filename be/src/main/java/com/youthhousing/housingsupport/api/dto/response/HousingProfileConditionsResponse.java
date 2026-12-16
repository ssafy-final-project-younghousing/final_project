package com.youthhousing.housingsupport.api.dto.response;

import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "HousingProfileConditionsResponse")
public record HousingProfileConditionsResponse(
        AgeBand ageBand,
        Integer birthYear,
        String regionSido,
        String regionSigungu,
        String bjdCode,
        List<Region> preferredRegions,
        HouseholdType householdType,
        Integer householdSize,
        IncomeBand incomeBand,
        Boolean isHomeless) {}
