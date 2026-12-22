package com.youthhousing.housingsupport.api.notice.dto.response;

import java.time.Instant;

/** 지원 찾기의 모집공고 목록에서 공고 한 건의 요약과 상세 이동 정보를 표시합니다. */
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
