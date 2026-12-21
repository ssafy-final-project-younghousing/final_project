package com.youthhousing.consultation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.consultation.domain.LegalAssessment.Seniority;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LegalAssessmentTest {

    /** 입주 체크: 전입·확정일자 2025-01-02 → 대항력 2025-01-03 0시, 순위 기준일 2025-01-03 */
    static LegalAssessment assess(UserFacts user) {
        FactSheet sheet = new FactSheet(Fixtures.leaseWithChecks(), user);
        return LegalAssessment.of(new AnalysisInput(21L, 2, 11L, 48_000_000L, 8_000_000L, sheet.entries()));
    }

    static UserFacts mortgageOn(String date) {
        return Fixtures.startedWith("2026-12-31")
                .with(FactKey.SENIOR_RIGHTS, FactAnswer.known("EXISTS"))
                .with(FactKey.SENIOR_MORTGAGE_DATE, FactAnswer.known(date))
                .with(FactKey.DEPOSIT_INSURANCE, FactAnswer.known("NOT_JOINED"));
    }

    @Test
    void 대항력은_전입_다음_날부터이고_순위_기준일은_대항력과_확정일자_중_늦은_날이다() {
        LegalAssessment assessment = assess(mortgageOn("2025-03-10"));

        assertThat(assessment.opposableFrom()).isEqualTo(LocalDate.of(2025, 1, 3));
        assertThat(assessment.priorityDate()).isEqualTo(LocalDate.of(2025, 1, 3));
    }

    @Test
    void 근저당_설정일을_순위_기준일과_비교한다() {
        assertThat(assess(mortgageOn("2025-03-10")).seniority()).isEqualTo(Seniority.TENANT_FIRST);
        assertThat(assess(mortgageOn("2025-01-03")).seniority()).isEqualTo(Seniority.SAME_DAY);
        assertThat(assess(mortgageOn("2025-01-02")).seniority()).isEqualTo(Seniority.MORTGAGE_FIRST);
    }

    @Test
    void 선순위_권리가_없으면_NONE_REGISTERED() {
        UserFacts user = Fixtures.startedWith("2026-12-31").with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE"));

        assertThat(assess(user).seniority()).isEqualTo(Seniority.NONE_REGISTERED);
    }

    @Test
    void 전입신고가_안_되는_집이면_대항력이_없고_근저당이_있으면_밀린다() {
        LegalAssessment assessment = assess(mortgageOn("2025-03-10")
                .with(FactKey.BUILDING_STATUS, FactAnswer.known("NO_MOVE_IN")));

        assertThat(assessment.opposableFrom()).isNull();
        assertThat(assessment.priorityDate()).isNull();
        assertThat(assessment.seniority()).isEqualTo(Seniority.MORTGAGE_FIRST);
        assertThat(assessment.building()).isEqualTo(BuildingStatus.NO_MOVE_IN);
        assertThat(assessment.notes()).noneMatch(note -> note.contains("기준액과 내 보증금 비교'를 넣으세요"));
        assertThat(assessment.notes()).anyMatch(note -> note.contains("받을 수 없습니다"));
    }

    @Test
    void 판단_보조에는_소액임차인_주의와_퇴거_전_임차권등기명령_안내가_들어간다() {
        LegalAssessment assessment = assess(mortgageOn("2025-03-10"));

        assertThat(assessment.notes()).anyMatch(note -> note.contains("제8조"));
        assertThat(assessment.notes()).anyMatch(note -> note.contains("임차권등기명령"));
    }

    @Test
    void 위반건축물이면_건물_안내가_들어간다() {
        LegalAssessment assessment = assess(mortgageOn("2025-03-10")
                .with(FactKey.BUILDING_STATUS, FactAnswer.known("VIOLATION")));

        assertThat(assessment.notes().getFirst()).contains("위반");
    }
}
