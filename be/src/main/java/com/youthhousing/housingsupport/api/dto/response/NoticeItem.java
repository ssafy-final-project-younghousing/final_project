package com.youthhousing.housingsupport.api.dto.response;

import java.time.Instant;

public record NoticeItem(
        long noticeId,
        String noticeKind,
        String pblancId,
        String houseSn,
        String title,
        String statusName,
        String supplyInsttName,
        String houseTypeName,
        String supplyTypeName,
        String brtcCode,
        String brtcName,
        String signguCode,
        String signguName,
        String complexName,
        String beginYmd,
        String endYmd,
        String winnerAnnounceYmd,
        Integer totalSupplyCount,
        Integer unitOptionCount,
        Long minDepositWon,
        Long minMonthlyRentWon,
        boolean amountUnitVerified,
        String noticeUrl,
        int activeVersionNo,
        Instant lastCheckedAt) {}
