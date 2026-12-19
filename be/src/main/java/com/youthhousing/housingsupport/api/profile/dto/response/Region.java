package com.youthhousing.housingsupport.api.profile.dto.response;

/** 지원 프로필과 비교 조건에서 선택한 관심 지역의 행정구역 정보를 표시합니다. */
public record Region(
    String regionSido,
    String regionSigungu,
    String bjdCode) {}
