package com.youthhousing.housing.adapter.in.web.market.dto.response;

import com.youthhousing.housing.application.result.market.BuildingView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

/** 건물 상세 조회에서 건축물대장 정보와 데이터 확인 상태를 반환합니다. */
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
