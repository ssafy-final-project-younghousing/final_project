package com.youthhousing.consultation.domain;

import static com.youthhousing.consultation.domain.Fixtures.leaseWithChecks;
import static com.youthhousing.consultation.domain.Fixtures.leaseWithoutChecks;
import static com.youthhousing.consultation.domain.Fixtures.startedWith;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuestionPlannerTest {

    static List<FactKey> pendingKeys(AutoFacts auto, UserFacts user) {
        return QuestionPlanner.pending(new FactSheet(auto, user)).stream().map(Question::questionId).toList();
    }

    @Test
    void 입주_체크가_있으면_선순위_권리와_반환보증만_묻는다() {
        assertThat(pendingKeys(leaseWithChecks(), startedWith("2026-12-31")))
                .containsExactly(FactKey.SENIOR_RIGHTS, FactKey.DEPOSIT_INSURANCE);
    }

    @Test
    void 입주_체크가_비어_있으면_전입신고일과_확정일자를_먼저_묻는다() {
        assertThat(pendingKeys(leaseWithoutChecks(), startedWith("2026-12-31")))
                .containsExactly(FactKey.MOVE_IN_REPORT_DATE, FactKey.FIXED_DATE, FactKey.SENIOR_RIGHTS, FactKey.DEPOSIT_INSURANCE);
    }

    @Test
    void 퇴거일만_답했으면_건물_상태를_가장_먼저_묻는다() {
        UserFacts user = UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known("2026-12-31"));

        assertThat(pendingKeys(leaseWithChecks(), user)).first().isEqualTo(FactKey.BUILDING_STATUS);
        assertThat(QuestionPlanner.question(FactKey.BUILDING_STATUS).evidenceDocument()).isEqualTo("건축물대장");
    }

    @Test
    void 전입신고가_안_되는_집이면_전입신고일과_확정일자는_묻지_않는다() {
        UserFacts user = startedWith("2026-12-31").with(FactKey.BUILDING_STATUS, FactAnswer.known("NO_MOVE_IN"));

        assertThat(pendingKeys(leaseWithoutChecks(), user))
                .containsExactly(FactKey.SENIOR_RIGHTS, FactKey.DEPOSIT_INSURANCE);
    }

    @Test
    void 선순위_권리가_있으면_근저당_설정일_질문이_생긴다() {
        UserFacts user = startedWith("2026-12-31").with(FactKey.SENIOR_RIGHTS, FactAnswer.known("EXISTS"));

        assertThat(pendingKeys(leaseWithChecks(), user))
                .containsExactly(FactKey.SENIOR_MORTGAGE_DATE, FactKey.DEPOSIT_INSURANCE);
    }

    @Test
    void 선순위_권리를_모르면_근저당_설정일도_묻는다() {
        UserFacts user = startedWith("2026-12-31").with(FactKey.SENIOR_RIGHTS, FactAnswer.unknown());

        assertThat(pendingKeys(leaseWithChecks(), user)).startsWith(FactKey.SENIOR_MORTGAGE_DATE);
    }

    @Test
    void 선순위_권리가_없으면_근저당_설정일은_묻지_않는다() {
        UserFacts user = startedWith("2026-12-31").with(FactKey.SENIOR_RIGHTS, FactAnswer.known("NONE"));

        assertThat(pendingKeys(leaseWithChecks(), user)).containsExactly(FactKey.DEPOSIT_INSURANCE);
    }

    @Test
    void 모름으로_답한_것은_다시_묻지_않고_모두_답하면_질문이_없다() {
        UserFacts user = startedWith("2026-12-31")
                .with(FactKey.SENIOR_RIGHTS, FactAnswer.unknown())
                .with(FactKey.SENIOR_MORTGAGE_DATE, FactAnswer.unknown())
                .with(FactKey.DEPOSIT_INSURANCE, FactAnswer.unknown());

        assertThat(pendingKeys(leaseWithChecks(), user)).isEmpty();
    }

    @Test
    void 사실표는_입주_체크를_우선하고_없으면_사용자_답을_USER_출처로_보여준다() {
        UserFacts user = startedWith("2026-12-31").with(FactKey.FIXED_DATE, FactAnswer.known("2025-01-03"));

        FactSheet withChecks = new FactSheet(leaseWithChecks(), user);
        FactSheet withoutChecks = new FactSheet(leaseWithoutChecks(), user);

        assertThat(withChecks.entry(FactKey.FIXED_DATE).source()).isEqualTo(FactSource.MOVE_IN_CHECK);
        assertThat(withChecks.value(FactKey.FIXED_DATE)).isEqualTo("2025-01-02");
        assertThat(withoutChecks.entry(FactKey.FIXED_DATE).source()).isEqualTo(FactSource.USER);
        assertThat(withoutChecks.value(FactKey.FIXED_DATE)).isEqualTo("2025-01-03");
        assertThat(withoutChecks.entry(FactKey.MOVE_IN_REPORT_DATE))
                .extracting(FactEntry::state, FactEntry::source)
                .containsExactly(FactState.MISSING, FactSource.MOVE_IN_CHECK);
    }

    @Test
    void 사실표는_FactKey_순서로_계약_값을_문자열로_담는다() {
        FactSheet sheet = new FactSheet(leaseWithChecks(), startedWith("2026-12-31"));

        assertThat(sheet.entries()).extracting(FactEntry::key).containsExactly(FactKey.values());
        assertThat(sheet.entry(FactKey.REMAINING))
                .extracting(FactEntry::value, FactEntry::state, FactEntry::source, FactEntry::label)
                .containsExactly("8000000", FactState.KNOWN, FactSource.LEASE, "미반환액");
    }
}
