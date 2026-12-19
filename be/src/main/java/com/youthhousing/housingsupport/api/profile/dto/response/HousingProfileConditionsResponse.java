package com.youthhousing.housingsupport.api.profile.dto.response;

import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 지원 조건 변경 비교에서 실제 평가에 사용한 변경 전·후 조건을 반환합니다. */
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
