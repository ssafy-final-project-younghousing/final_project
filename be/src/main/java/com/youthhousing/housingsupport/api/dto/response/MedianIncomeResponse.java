package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "MedianIncomeResponse")
public record MedianIncomeResponse(int baseYear, String sourceNotice, List<IncomeRow> items) {}
