package com.youthhousing.consultation.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Objects;

/**
 * 사용자가 답한 사실 하나. consultation_case.facts JSON의 값 부분이다.
 * 예 {@code {"state": "KNOWN", "value": "2026-12-31"}}, {@code {"state": "UNKNOWN"}}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FactAnswer(FactState state, String value) {

    public FactAnswer {
        Objects.requireNonNull(state, "state");
        if (state == FactState.MISSING) {
            throw new IllegalArgumentException("MISSING은 저장하지 않는다 (답이 없으면 facts에 키가 없음)");
        }
        if ((state == FactState.KNOWN) != (value != null)) {
            throw new IllegalArgumentException("KNOWN일 때만 값이 있다: " + state + ", " + value);
        }
    }

    public static FactAnswer known(String value) {
        return new FactAnswer(FactState.KNOWN, value);
    }

    public static FactAnswer unknown() {
        return new FactAnswer(FactState.UNKNOWN, null);
    }
}
