package com.youthhousing.consultation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalysisResult.PendingCheck;
import com.youthhousing.consultation.domain.AnalysisResult.Procedure;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResultGuardTest {

    static AnalysisInput input(UserFacts user) {
        FactSheet sheet = new FactSheet(Fixtures.leaseWithChecks(), user);  // 전입·확정일자 2025-01-02
        return new AnalysisInput(21L, 2, 11L, 48_000_000L, 8_000_000L, sheet.entries());
    }

    static UserFacts facts(String building, String mortgage, String insurance) {
        UserFacts user = Fixtures.startedWith("2026-12-31")
                .with(FactKey.BUILDING_STATUS, FactAnswer.known(building))
                .with(FactKey.DEPOSIT_INSURANCE, insurance == null ? FactAnswer.unknown() : FactAnswer.known(insurance));
        return mortgage == null
                ? user.with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE"))
                : user.with(FactKey.SENIOR_RIGHTS, FactAnswer.known("EXISTS"))
                        .with(FactKey.SENIOR_MORTGAGE_DATE, FactAnswer.known(mortgage));
    }

    static Condition met(String description, FactKey... keys) {
        return new Condition(description, ConditionStatus.MET, List.of(keys), List.of(1L));
    }

    static AnalysisResult claimable(List<Condition> conditions, List<PendingCheck> checks) {
        return new AnalysisResult(Judgement.CLAIMABLE, "요약", 8_000_000L, List.of(), conditions, List.of(), List.of(),
                checks, AnalysisResult.DISCLAIMER);
    }

    static AnalysisResult guard(AnalysisResult result, AnalysisInput input) {
        return ResultGuard.apply(result, input, LegalAssessment.of(input));
    }

    static ConditionStatus status(AnalysisResult result, String description) {
        return result.conditions().stream().filter(c -> c.description().equals(description))
                .map(Condition::status).findFirst().orElseThrow();
    }

    @Test
    void 반환보증_미가입인데_충족이라고_하면_미충족으로_바로잡는다() {
        AnalysisInput input = input(facts("NORMAL", "2025-03-10", "NOT_JOINED"));
        AnalysisResult result = claimable(List.of(
                met("대항력", FactKey.MOVE_IN_REPORT_DATE),
                met("반환보증", FactKey.DEPOSIT_INSURANCE)), List.of());

        AnalysisResult guarded = guard(result, input);

        assertThat(status(guarded, "반환보증")).isEqualTo(ConditionStatus.NOT_MET);
        assertThat(status(guarded, "대항력")).isEqualTo(ConditionStatus.MET);
        assertThat(guarded.judgement()).isEqualTo(Judgement.CLAIMABLE);
    }

    @Test
    void 근저당이_먼저인데_보증도_없으면_청구_가능을_회수_어려움으로_낮춘다() {
        AnalysisInput input = input(facts("NORMAL", "2025-01-02", "NOT_JOINED"));
        AnalysisResult result = claimable(List.of(
                met("대항력", FactKey.MOVE_IN_REPORT_DATE),
                met("선순위", FactKey.SENIOR_MORTGAGE_DATE)), List.of());

        AnalysisResult guarded = guard(result, input);

        assertThat(status(guarded, "선순위")).isEqualTo(ConditionStatus.NOT_MET);
        assertThat(guarded.judgement()).isEqualTo(Judgement.DIFFICULT);
    }

    @Test
    void 전입신고가_안_되는_집이면_전입_관련_충족을_미충족으로_하고_회수_어려움으로_낮춘다() {
        AnalysisInput input = input(facts("NO_MOVE_IN", null, "NOT_JOINED"));
        AnalysisResult result = claimable(List.of(met("대항력", FactKey.MOVE_IN_REPORT_DATE)), List.of());

        AnalysisResult guarded = guard(result, input);

        assertThat(status(guarded, "대항력")).isEqualTo(ConditionStatus.NOT_MET);
        assertThat(guarded.judgement()).isEqualTo(Judgement.DIFFICULT);
    }

    static AnalysisResult withRegistrationStep(AnalysisInput input) {
        AnalysisResult base = claimable(List.of(met("대항력", FactKey.MOVE_IN_REPORT_DATE)), List.of());
        List<Procedure> procedures = List.of(
                new Procedure(1, "보증금 반환 요청 내용증명 발송", "임대인에게 보증금 반환을 서면으로 요청합니다.", List.of("내용증명"), List.of()),
                new Procedure(2, "임차권등기명령 신청", "임차권등기명령을 신청하여 대항력과 우선변제권을 확보합니다.",
                        List.of("임대차계약서"), List.of(2L)));
        return guard(new AnalysisResult(base.judgement(), base.summary(), base.remaining(), base.usedFactKeys(),
                base.conditions(), procedures, List.of(), List.of(), base.disclaimer()), input);
    }

    @Test
    void 전입신고가_안_되는_집이면_임차권등기명령_설명에_뒤_순위_한계를_담는다() {
        AnalysisResult guarded = withRegistrationStep(input(facts("NO_MOVE_IN", "2025-03-10", "NOT_JOINED")));

        Procedure registration = guarded.procedures().get(1);
        assertThat(registration.description()).isEqualTo(ResultGuard.NO_MOVE_IN_LEASE_REGISTRATION).contains("뒤 순위");
        assertThat(registration.documents()).containsExactly("임대차계약서");
        assertThat(registration.citationIds()).containsExactly(2L);
        assertThat(guarded.procedures().get(0).description()).isEqualTo("임대인에게 보증금 반환을 서면으로 요청합니다.");
    }

    @Test
    void 전입신고가_되는_집이면_임차권등기명령_설명을_바꾸지_않는다() {
        AnalysisResult guarded = withRegistrationStep(input(facts("NORMAL", "2025-03-10", "NOT_JOINED")));

        assertThat(guarded.procedures().get(1).description()).isEqualTo("임차권등기명령을 신청하여 대항력과 우선변제권을 확보합니다.");
    }

    @Test
    void 주거용이_아닌_건물이고_보증이_없으면_추가_확인_필요로_낮춘다() {
        AnalysisInput input = input(facts("NON_RESIDENTIAL", null, "NOT_JOINED"));
        AnalysisResult result = claimable(List.of(met("대항력", FactKey.MOVE_IN_REPORT_DATE)), List.of());

        assertThat(guard(result, input).judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
    }

    @Test
    void 보증에_가입했으면_근저당이_먼저여도_청구_가능을_유지한다() {
        AnalysisInput input = input(facts("NORMAL", "2025-01-02", "JOINED"));
        AnalysisResult result = claimable(List.of(met("반환보증", FactKey.DEPOSIT_INSURANCE)), List.of());

        assertThat(guard(result, input).judgement()).isEqualTo(Judgement.CLAIMABLE);
    }

    @Test
    void 모른다고_답한_사실에_기댄_충족은_확인_필요로_낮추고_확인할_사항을_채운다() {
        AnalysisInput input = input(facts("NORMAL", null, null));  // 반환보증 모름
        AnalysisResult result = claimable(List.of(
                met("대항력", FactKey.MOVE_IN_REPORT_DATE),
                met("반환보증", FactKey.DEPOSIT_INSURANCE)), List.of());

        AnalysisResult guarded = guard(result, input);

        assertThat(status(guarded, "반환보증")).isEqualTo(ConditionStatus.UNKNOWN);
        assertThat(guarded.pendingChecks()).isNotEmpty();
        assertThat(guarded.pendingChecks()).extracting(PendingCheck::evidenceDocument).isNotEmpty();
    }

    @Test
    void 충족된_조건이_하나도_없으면_청구_가능이_될_수_없다() {
        AnalysisInput input = input(facts("NORMAL", null, null));
        AnalysisResult result = claimable(List.of(met("반환보증", FactKey.DEPOSIT_INSURANCE)), List.of());

        assertThat(guard(result, input).judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
    }
}
