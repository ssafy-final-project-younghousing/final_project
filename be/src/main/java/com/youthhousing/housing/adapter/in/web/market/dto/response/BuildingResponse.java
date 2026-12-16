package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.BuildingView;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
@Schema(name = "BuildingResponse")
public record BuildingResponse(
        Long buildingLedgerId,
        String mgmBldrgstPk,
        String titleKind,
        String buildingName,
        String mainPurposeName,
        String etcPurpose,
        String structureName,
        String useApprovalYmd,
        Integer groundFloors,
        Integer undergroundFloors,
        Integer householdCnt,
        BigDecimal totalAreaM2,
        BigDecimal platAreaM2,
        boolean isViolationChecked,
        String noticeMessage,
        Instant fetchedAt,
        String cacheStatus) {
    public static BuildingResponse from(BuildingView result) {
        return new BuildingResponse(
                result.buildingLedgerId(),
                result.mgmBldrgstPk(),
                result.titleKind(),
                result.buildingName(),
                result.mainPurposeName(),
                result.etcPurpose(),
                result.structureName(),
                result.useApprovalYmd(),
                result.groundFloors(),
                result.undergroundFloors(),
                result.householdCnt(),
                result.totalAreaM2(),
                result.platAreaM2(),
                result.isViolationChecked(),
                result.noticeMessage(),
                result.fetchedAt(),
                result.cacheStatus());
    }
}
