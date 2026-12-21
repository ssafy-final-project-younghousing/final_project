package com.youthhousing.consultation.domain;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * 계약 값(자동) + 사용자 답변을 합친 "지금 이 상담의 사실 전체".
 * 질문 계획({@link QuestionPlanner}), 응답의 facts, AI 입력 스냅샷이 모두 이것 하나에서 나온다.
 */
public record FactSheet(AutoFacts auto, UserFacts user) {

    public FactEntry entry(FactKey key) {
        return switch (key) {
            case DEPOSIT -> known(key, String.valueOf(auto.deposit()));
            case REMAINING -> known(key, String.valueOf(auto.remaining()));
            case LEASE_START_DATE -> known(key, auto.leaseStartDate().toString());
            case LEASE_END_DATE -> known(key, auto.leaseEndDate().toString());
            case MOVE_IN_REPORT_DATE -> moveInCheck(key, auto.moveInReportDate());
            case FIXED_DATE -> moveInCheck(key, auto.fixedDate());
            case BUILDING_STATUS, MOVE_OUT_DATE, SENIOR_RIGHTS, SENIOR_MORTGAGE_DATE, DEPOSIT_INSURANCE ->
                    FactEntry.of(key, FactSource.USER, user.get(key).orElse(null));
        };
    }

    /** FactKey 선언 순서대로 전부 */
    public List<FactEntry> entries() {
        return Arrays.stream(FactKey.values()).map(this::entry).toList();
    }

    public FactState state(FactKey key) {
        return entry(key).state();
    }

    /** KNOWN이면 값, 아니면 null */
    public String value(FactKey key) {
        return entry(key).value();
    }

    /** 입주 체크에 값이 있으면 그것이 우선, 없으면 사용자가 답한 값 */
    private FactEntry moveInCheck(FactKey key, LocalDate fromCheck) {
        if (fromCheck != null) {
            return new FactEntry(key, key.label(), fromCheck.toString(), FactState.KNOWN, FactSource.MOVE_IN_CHECK);
        }
        return user.get(key)
                .map(answer -> FactEntry.of(key, FactSource.USER, answer))
                .orElseGet(() -> FactEntry.of(key, FactSource.MOVE_IN_CHECK, null));
    }

    private static FactEntry known(FactKey key, String value) {
        return new FactEntry(key, key.label(), value, FactState.KNOWN, FactSource.LEASE);
    }
}
