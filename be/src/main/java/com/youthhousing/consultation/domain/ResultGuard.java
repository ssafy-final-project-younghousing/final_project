package com.youthhousing.consultation.domain;

import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalysisResult.PendingCheck;
import com.youthhousing.consultation.domain.AnalysisResult.Procedure;
import com.youthhousing.consultation.domain.LegalAssessment.Seniority;
import java.util.ArrayList;
import java.util.List;

/**
 * 인용 검증을 마친 결과를 사실과 서버 판단 보조({@link LegalAssessment})에 맞게 보정한다. AI가 프롬프트 규칙을 어겨도
 * 사용자에게 지나치게 낙관적인 결과가 나가지 않게 하는 마지막 단계다.
 * <ol>
 *   <li>"모름"인 사실에 기댄 충족(MET)은 확인 필요(UNKNOWN)로 낮춘다</li>
 *   <li>반환보증 미가입, 전입신고 불가처럼 사실이 보호 요건을 갖추지 못했다고 말하는데 충족(MET)이면 미충족(NOT_MET)으로 바꾼다</li>
 *   <li>판단 상한: 근저당이 앞서거나 전입신고가 안 되는데 반환보증도 없으면 "청구 가능"을 "회수 어려움"으로,
 *       주거용이 아닌 건물이면 "추가 확인 필요"로 낮춘다. 충족된 조건이 하나도 없으면 "청구 가능"이 될 수 없다</li>
 *   <li>확인할 사항이 빠졌으면 "모름"인 사실과 확인 필요(UNKNOWN) 조건에서 채운다</li>
 *   <li>전입신고가 안 되는 집이면 임차권등기명령 절차 설명을 한계(등기 때부터 효력, 앞선 권리보다 뒤 순위)가 담긴 문구로 바꾼다.
 *       "이사 전에 신청해 대항력을 유지"는 대항력이 처음부터 없는 이 경우에 틀린 설명이다</li>
 * </ol>
 */
public final class ResultGuard {

    /** 전입신고가 안 되는 집의 임차권등기명령 설명 (주택임대차보호법 제3조의3 제5항) */
    static final String NO_MOVE_IN_LEASE_REGISTRATION = "임대차가 끝났는데 보증금을 받지 못했으면 주택 소재지 관할 법원에 신청합니다. "
            + "전입신고가 안 되는 곳이라도 임차권등기를 마치면 그때부터 대항력과 우선변제권이 생기지만, 효력은 등기한 날부터라 "
            + "그보다 먼저 등기된 근저당 등 권리보다는 뒤 순위이고 경매 때 그 권리자가 먼저 배당받습니다.";

    private ResultGuard() {
    }

    public static AnalysisResult apply(AnalysisResult result, AnalysisInput input, LegalAssessment assessment) {
        List<Condition> conditions = result.conditions().stream()
                .map(condition -> correct(condition, input, assessment))
                .toList();
        Judgement judgement = cap(result.judgement(), conditions, input, assessment);
        List<PendingCheck> pendingChecks = fillPendingChecks(result.pendingChecks(), conditions, input);
        List<Procedure> procedures = assessment.building() == BuildingStatus.NO_MOVE_IN
                ? result.procedures().stream().map(ResultGuard::explainLimitedRegistration).toList()
                : result.procedures();
        return new AnalysisResult(judgement, result.summary(), result.remaining(), result.usedFactKeys(), conditions,
                procedures, result.precedentComparisons(), pendingChecks, result.disclaimer());
    }

    private static Procedure explainLimitedRegistration(Procedure procedure) {
        if (procedure.title() == null || !procedure.title().contains("임차권등기")) {
            return procedure;
        }
        return new Procedure(procedure.order(), procedure.title(), NO_MOVE_IN_LEASE_REGISTRATION, procedure.documents(),
                procedure.citationIds());
    }

    private static Condition correct(Condition condition, AnalysisInput input, LegalAssessment assessment) {
        if (condition.status() != ConditionStatus.MET) {
            return condition;
        }
        if (contradicted(condition, input, assessment)) {
            return withStatus(condition, ConditionStatus.NOT_MET);
        }
        // 질문을 모두 마친 뒤 분석하므로 MISSING은 "해당 없어 묻지 않음"이다. 사용자가 모른다고 한 것(UNKNOWN)만 본다
        boolean reliesOnUnknown = condition.factKeys().stream()
                .anyMatch(key -> input.fact(key).state() == FactState.UNKNOWN);
        return reliesOnUnknown ? withStatus(condition, ConditionStatus.UNKNOWN) : condition;
    }

    private static boolean contradicted(Condition condition, AnalysisInput input, LegalAssessment assessment) {
        List<FactKey> keys = condition.factKeys();
        FactEntry insurance = input.fact(FactKey.DEPOSIT_INSURANCE);
        if (keys.contains(FactKey.DEPOSIT_INSURANCE) && insurance.state() == FactState.KNOWN
                && DepositInsurance.NOT_JOINED.name().equals(insurance.value())) {
            return true;
        }
        if (assessment.building() == BuildingStatus.NO_MOVE_IN
                && (keys.contains(FactKey.MOVE_IN_REPORT_DATE) || keys.contains(FactKey.FIXED_DATE))) {
            return true;
        }
        return keys.contains(FactKey.SENIOR_MORTGAGE_DATE) && assessment.seniority() == Seniority.MORTGAGE_FIRST;
    }

    private static Judgement cap(Judgement judgement, List<Condition> conditions, AnalysisInput input,
                                 LegalAssessment assessment) {
        if (judgement != Judgement.CLAIMABLE) {
            return judgement;
        }
        boolean insured = input.fact(FactKey.DEPOSIT_INSURANCE).state() == FactState.KNOWN
                && DepositInsurance.JOINED.name().equals(input.fact(FactKey.DEPOSIT_INSURANCE).value());
        boolean noProtection = assessment.seniority() == Seniority.MORTGAGE_FIRST
                || assessment.building() == BuildingStatus.NO_MOVE_IN;
        if (noProtection && !insured) {
            return Judgement.DIFFICULT;
        }
        if (assessment.building() == BuildingStatus.NON_RESIDENTIAL && !insured) {
            return Judgement.NEEDS_MORE_INFO;
        }
        boolean anyMet = conditions.stream().anyMatch(c -> c.status() == ConditionStatus.MET);
        return anyMet ? judgement : Judgement.NEEDS_MORE_INFO;
    }

    private static List<PendingCheck> fillPendingChecks(List<PendingCheck> checks, List<Condition> conditions,
                                                        AnalysisInput input) {
        List<PendingCheck> filled = new ArrayList<>(checks);
        for (FactEntry fact : input.facts()) {
            if (fact.key().answerable() && fact.state() == FactState.UNKNOWN && !mentions(filled, fact.label())) {
                filled.add(new PendingCheck(fact.label() + " 확인", QuestionPlanner.question(fact.key()).evidenceDocument()));
            }
        }
        if (filled.isEmpty()) {
            conditions.stream()
                    .filter(c -> c.status() == ConditionStatus.UNKNOWN)
                    .forEach(c -> filled.add(new PendingCheck(c.description() + " — 확인 필요", null)));
        }
        return filled;
    }

    private static boolean mentions(List<PendingCheck> checks, String label) {
        return checks.stream().anyMatch(check -> check.description().contains(label));
    }

    private static Condition withStatus(Condition condition, ConditionStatus status) {
        return new Condition(condition.description(), status, condition.factKeys(), condition.citationIds());
    }
}
