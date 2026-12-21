package com.youthhousing.consultation.domain;

/** 상담 사실 항목 (OpenAPI FactKey). 선언 순서가 곧 화면 표시 순서이자 질문 순서다 */
public enum FactKey {
    DEPOSIT("보증금", FactSource.LEASE),
    REMAINING("미반환액", FactSource.LEASE),
    LEASE_START_DATE("계약 시작일", FactSource.LEASE),
    LEASE_END_DATE("계약 종료일", FactSource.LEASE),
    BUILDING_STATUS("건물 용도·위반 여부", FactSource.USER),
    MOVE_IN_REPORT_DATE("전입신고일", FactSource.MOVE_IN_CHECK),
    FIXED_DATE("확정일자", FactSource.MOVE_IN_CHECK),
    MOVE_OUT_DATE("퇴거일", FactSource.USER),
    SENIOR_RIGHTS("등기상 선순위 권리", FactSource.USER),
    SENIOR_MORTGAGE_DATE("선순위 근저당 설정일", FactSource.USER),
    DEPOSIT_INSURANCE("전세보증금 반환보증 가입", FactSource.USER);

    private final String label;
    private final FactSource source;

    FactKey(String label, FactSource source) {
        this.label = label;
        this.source = source;
    }

    public String label() {
        return label;
    }

    /** 기본 출처. 입주 체크 값이 없어 사용자에게 물어 받으면 그 사실의 출처는 USER가 된다 ({@link FactSheet}) */
    public FactSource source() {
        return source;
    }

    /** 사용자 답변(consultation_case.facts)에 저장될 수 있는 항목. 계약 값은 저장하지 않고 매번 다시 읽는다 */
    public boolean answerable() {
        return source != FactSource.LEASE;
    }
}
