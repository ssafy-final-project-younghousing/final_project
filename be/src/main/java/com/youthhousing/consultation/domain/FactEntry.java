package com.youthhousing.consultation.domain;

/** 화면과 AI 입력에 쓰는 사실 한 줄 (OpenAPI FactEntry). value는 state가 KNOWN일 때만 있다 */
public record FactEntry(FactKey key, String label, String value, FactState state, FactSource source) {

    static FactEntry of(FactKey key, FactSource source, FactAnswer answer) {
        if (answer == null) {
            return new FactEntry(key, key.label(), null, FactState.MISSING, source);
        }
        return new FactEntry(key, key.label(), answer.value(), answer.state(), source);
    }
}
