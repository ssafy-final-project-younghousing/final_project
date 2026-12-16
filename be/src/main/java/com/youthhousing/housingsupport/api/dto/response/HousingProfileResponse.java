package com.youthhousing.housingsupport.api.dto.response;

import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "HousingProfileResponse")
public record HousingProfileResponse(
        boolean exists,
        AgeBand ageBand,
        Integer birthYear,
        String regionSido,
        String regionSigungu,
        String bjdCode,
        List<Region> preferredRegions,
        HouseholdType householdType,
        Integer householdSize,
        IncomeBand incomeBand,
        Boolean isHomeless,
        Instant updatedAt) {}
