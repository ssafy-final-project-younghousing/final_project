package com.youthhousing.consultation.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 규칙 기반 추가 질문 계획 (DEC-34, DEC-47). AI를 쓰지 않는다: 같은 사실이면 언제나 같은 질문이 같은 순서로 나온다.
 * <ul>
 *   <li>계약 값(보증금·미반환액·계약 기간)은 묻지 않는다</li>
 *   <li>전입신고일·확정일자는 입주 체크(B-04)에 값이 없을 때만 묻는다</li>
 *   <li>선순위 근저당 설정일은 선순위 권리를 답했고 그 답이 "없음"이 아닐 때만 묻는다</li>
 *   <li>건물 상태를 먼저 묻고, "전입신고가 안 되는 곳"이면 전입신고일·확정일자는 묻지 않는다
 *       (확정일자만으로는 우선변제 요건을 갖추지 못한다)</li>
 *   <li>이미 답한 것(모름 포함)은 다시 묻지 않는다</li>
 * </ul>
 */
public final class QuestionPlanner {

    private static final List<Question.Option> SENIOR_RIGHTS_OPTIONS = List.of(
            new Question.Option(SeniorRights.NONE.name(), SeniorRights.NONE.label()),
            new Question.Option(SeniorRights.EXISTS.name(), SeniorRights.EXISTS.label()));

    private static final List<Question.Option> DEPOSIT_INSURANCE_OPTIONS = List.of(
            new Question.Option(DepositInsurance.JOINED.name(), DepositInsurance.JOINED.label()),
            new Question.Option(DepositInsurance.NOT_JOINED.name(), DepositInsurance.NOT_JOINED.label()));

    private static final List<Question.Option> BUILDING_STATUS_OPTIONS = java.util.Arrays.stream(BuildingStatus.values())
            .map(status -> new Question.Option(status.name(), status.label()))
            .toList();

    private QuestionPlanner() {
    }

    /** 지금 남은 질문 전부 (첫 번째가 지금 답할 질문). 비어 있으면 분석을 시작할 수 있다 */
    public static List<Question> pending(FactSheet sheet) {
        List<Question> questions = new ArrayList<>();
        for (FactKey key : FactKey.values()) {
            if (key.answerable() && sheet.state(key) == FactState.MISSING && applies(key, sheet)) {
                questions.add(question(key));
            }
        }
        return questions;
    }

    /** 사실 항목별 질문 문구 */
    public static Question question(FactKey key) {
        return switch (key) {
            case BUILDING_STATUS -> new Question(key,
                    "건축물대장에서 이 집 건물 상태를 확인해 주세요. 어디에 해당하나요? (여러 개면 아래쪽 항목을 골라 주세요)",
                    Question.AnswerType.CHOICE, BUILDING_STATUS_OPTIONS, "건축물대장", true, false);
            case MOVE_IN_REPORT_DATE -> date(key, "전입신고는 언제 하셨나요?", "주민등록초본", true, true);
            case FIXED_DATE -> date(key, "임대차계약서에 확정일자를 받은 날은 언제인가요?", "확정일자가 찍힌 임대차계약서", true, true);
            case MOVE_OUT_DATE -> date(key, "퇴거일(예정일 포함)은 언제인가요?", null, false, false);
            case SENIOR_RIGHTS -> new Question(key, "등기사항증명서에 내 보증금보다 먼저 설정된 근저당 등 권리가 있나요?",
                    Question.AnswerType.CHOICE, SENIOR_RIGHTS_OPTIONS, "등기사항증명서", true, false);
            case SENIOR_MORTGAGE_DATE -> date(key, "선순위 근저당 설정일은 언제인가요?", "등기사항증명서", true, true);
            case DEPOSIT_INSURANCE -> new Question(key, "전세보증금 반환보증(HUG)에 가입하셨나요?",
                    Question.AnswerType.CHOICE, DEPOSIT_INSURANCE_OPTIONS, "보증서", true, false);
            case DEPOSIT, REMAINING, LEASE_START_DATE, LEASE_END_DATE ->
                    throw new IllegalArgumentException("계약 값은 묻지 않는다: " + key);
        };
    }

    private static boolean applies(FactKey key, FactSheet sheet) {
        if (key == FactKey.MOVE_IN_REPORT_DATE || key == FactKey.FIXED_DATE) {
            return !BuildingStatus.NO_MOVE_IN.name().equals(sheet.value(FactKey.BUILDING_STATUS));
        }
        if (key != FactKey.SENIOR_MORTGAGE_DATE) {
            return true;
        }
        FactState rights = sheet.state(FactKey.SENIOR_RIGHTS);
        if (rights == FactState.MISSING) {
            return false;  // 선순위 권리를 먼저 묻는다. 답에 따라 이 질문이 생기거나 사라진다
        }
        return !(rights == FactState.KNOWN && SeniorRights.NONE.name().equals(sheet.value(FactKey.SENIOR_RIGHTS)));
    }

    private static Question date(FactKey key, String text, String evidence, boolean allowUnknown, boolean notAfterToday) {
        return new Question(key, text, Question.AnswerType.DATE, List.of(), evidence, allowUnknown, notAfterToday);
    }
}
