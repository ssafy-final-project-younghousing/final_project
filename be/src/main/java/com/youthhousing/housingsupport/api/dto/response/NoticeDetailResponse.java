package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "NoticeDetailResponse")
public record NoticeDetailResponse(
        long noticeId,
        String noticeKind,
        String pblancId,
        String houseSn,
        String beforePblancId,
        String statusName,
        String title,
        String supplyInsttName,
        String houseTypeName,
        String supplyTypeName,
        String brtcCode,
        String brtcName,
        String signguCode,
        String signguName,
        String fullAddress,
        String roadName,
        String refLegalDongName,
        String pnu,
        String complexName,
        String heatMethodName,
        Integer totalHouseholdCount,
        Integer supplyHoCount,
        String rcritPblancYmd,
        String beginYmd,
        String endYmd,
        String winnerAnnounceYmd,
        Integer totalSupplyCount,
        String minDepositRaw,
        String minMonthlyRentRaw,
        String minDownPaymentRaw,
        String minMidPaymentRaw,
        String minBalanceRaw,
        Long minDepositWon,
        Long minMonthlyRentWon,
        boolean amountUnitVerified,
        String unitNoticeMessage,
        String noticeUrl,
        String pcUrl,
        String mobileUrl,
        String contactText,
        int activeVersionNo,
        Instant lastCheckedAt) {}
