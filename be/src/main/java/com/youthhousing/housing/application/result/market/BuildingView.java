package com.youthhousing.housing.application.result.market;

import java.math.BigDecimal;
import java.time.Instant;

public record BuildingView(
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
        String cacheStatus) {}
