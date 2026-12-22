package com.youthhousing.consultation.domain;

/**
 * 건물 상태 (건축물대장 기준, 사용자 답변). 주택임대차보호법 적용과 대항력 요건에 영향을 준다.
 * 하나만 고른다. 여러 문제가 겹치면 보호에 더 큰 영향을 주는 쪽(전입신고 불가 > 비주거 용도 > 위반건축물)을 고르도록 안내한다.
 */
public enum BuildingStatus {
    /** 주거용이고 위반건축물 표시가 없음 */
    NORMAL("주거용, 위반 표시 없음"),
    /** 건축물대장에 위반건축물로 표시됨 (불법 증축·용도 변경 등) */
    VIOLATION("위반건축물로 표시됨"),
    /** 공부상 주거용이 아님 (근린생활시설·사무실 등) */
    NON_RESIDENTIAL("주거용이 아닌 용도(근린생활시설·사무실 등)"),
    /** 전입신고를 할 수 없는 곳 */
    NO_MOVE_IN("전입신고가 안 되는 곳");

    private final String label;

    BuildingStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
