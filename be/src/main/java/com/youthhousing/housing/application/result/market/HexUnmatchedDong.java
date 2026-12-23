package com.youthhousing.housing.application.result.market;

/** 좌표 미매칭 등으로 H3 셀에 귀속되지 못한 거래의 법정동별 요약. */
public record HexUnmatchedDong(
    String bjdCode,
    String sggCode,
    String umdName,
    int txCount,
    String reason) {}
