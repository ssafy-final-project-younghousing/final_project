package com.youthhousing.housingsupport.api;

/** 주거 지원 API의 검토용 입력·오류 예제입니다. */
public final class HousingSupportApiExamples {

    private HousingSupportApiExamples() {}

    public static final String POLICY_COMPARISON =
            """
            {"baseline":{"ageBand":"AGE_19_34","regionSido":"서울특별시","regionSigungu":"관악구","householdType":"YOUTH_SINGLE","householdSize":1,"incomeBand":"BETWEEN_50_100","isHomeless":true},"changes":{"regionSigungu":"마포구"},"page":0,"size":20}
            """;

    public static final String INVALID_REQUEST =
            """
            {"error":{"code":"INVALID_REQUEST","message":"요청 입력을 확인해 주세요.","fields":[{"field":"householdSize","reason":"1 이상이어야 합니다."}]}}
            """;

    public static final String UNAVAILABLE =
            """
            {"error":{"code":"SERVICE_UNAVAILABLE","message":"아직 구현되지 않은 기능입니다.","fields":[]}}
            """;

    public static final String AUTH_REQUIRED =
            """
            {"error":{"code":"AUTH_REQUIRED","message":"로그인이 필요합니다.","fields":[]}}
            """;
}
