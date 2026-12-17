package com.youthhousing.consultation.domain;

/** 등기상 선순위 권리(근저당 등). UNKNOWN은 B-08 시작 요청에서만 오고, 사실로는 state=UNKNOWN으로 저장한다 */
public enum SeniorRights {
    NONE("없음"),
    EXISTS("있음"),
    UNKNOWN("모름");

    private final String label;

    SeniorRights(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
