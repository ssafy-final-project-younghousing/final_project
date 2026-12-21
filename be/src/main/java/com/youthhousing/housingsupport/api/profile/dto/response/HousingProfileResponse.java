package com.youthhousing.housingsupport.api.profile.dto.response;

import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** 지원 조건 입력·프로필 화면에서 저장된 지원 조건과 프로필 존재 여부를 반환합니다. */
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
