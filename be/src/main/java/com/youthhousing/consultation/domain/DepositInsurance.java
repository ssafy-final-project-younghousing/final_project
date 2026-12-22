package com.youthhousing.consultation.domain;

/** 전세보증금 반환보증(HUG) 가입 여부. 첫 버전은 HUG만 다룬다. UNKNOWN은 state=UNKNOWN으로 저장한다 */
public enum DepositInsurance {
    JOINED("가입"),
    NOT_JOINED("미가입"),
    UNKNOWN("모름");

    private final String label;

    DepositInsurance(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
