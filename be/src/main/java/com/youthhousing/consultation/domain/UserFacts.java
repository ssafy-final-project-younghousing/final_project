package com.youthhousing.consultation.domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** 사용자가 답한 사실 모음 (불변). consultation_case.facts에 그대로 저장한다. 계약 값은 담지 않는다 */
public final class UserFacts {

    private static final UserFacts EMPTY = new UserFacts(new EnumMap<>(FactKey.class));

    private final Map<FactKey, FactAnswer> answers;

    private UserFacts(EnumMap<FactKey, FactAnswer> answers) {
        this.answers = Collections.unmodifiableMap(answers);
    }

    public static UserFacts empty() {
        return EMPTY;
    }

    public static UserFacts of(Map<FactKey, FactAnswer> answers) {
        UserFacts facts = EMPTY;
        for (var entry : answers.entrySet()) {
            facts = facts.with(entry.getKey(), entry.getValue());
        }
        return facts;
    }

    /** 답 하나를 더한 새 모음을 돌려준다 */
    public UserFacts with(FactKey key, FactAnswer answer) {
        if (!key.answerable()) {
            throw new IllegalArgumentException("계약 값은 사용자 사실로 저장하지 않는다: " + key);
        }
        EnumMap<FactKey, FactAnswer> copy = answers.isEmpty() ? new EnumMap<>(FactKey.class) : new EnumMap<>(answers);
        copy.put(key, answer);
        return new UserFacts(copy);
    }

    public Optional<FactAnswer> get(FactKey key) {
        return Optional.ofNullable(answers.get(key));
    }

    public Map<FactKey, FactAnswer> asMap() {
        return answers;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof UserFacts other && answers.equals(other.answers);
    }

    @Override
    public int hashCode() {
        return answers.hashCode();
    }

    @Override
    public String toString() {
        return "UserFacts" + answers;
    }
}
