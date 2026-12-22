package com.youthhousing.housing.adapter.in.web;

/** Swagger 검토용 입력·오류 예제입니다. 실제 계산 결과나 공급자 데이터가 아닙니다. */
public final class ContractExamples {

    private ContractExamples() {}

    public static final String EXPENSE =
            """
{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,"loanAnnualRatePct":3.0,"loanRepaymentType":"INTEREST_ONLY"}
""";

    public static final String SIMULATION =
            """
{"baseline":{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,"loanAnnualRatePct":3.0,"loanRepaymentType":"INTEREST_ONLY"},"scenarios":[{"scenarioKey":"rate-down","input":{"monthlyRentManwon":45,"maintenanceFeeManwon":8,"loanPrincipalManwon":1500,"loanAnnualRatePct":2.5,"loanRepaymentType":"INTEREST_ONLY"}}]}
""";

    public static final String INVALID_REQUEST =
            """
{"error":{"code":"INVALID_REQUEST","message":"요청 입력을 확인해 주세요.","fields":[{"field":"monthlyRentManwon","reason":"0 이상이어야 합니다."}]}}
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
