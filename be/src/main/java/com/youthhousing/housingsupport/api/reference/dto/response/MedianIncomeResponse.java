package com.youthhousing.housingsupport.api.reference.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 지원 조건 입력의 소득 기준 안내에서 기준 연도·출처와 가구별 소득표를 반환합니다. */
@Schema(name = "MedianIncomeResponse")
public record MedianIncomeResponse(
    int baseYear,
    String sourceNotice,
    List<IncomeRow> items) {}
