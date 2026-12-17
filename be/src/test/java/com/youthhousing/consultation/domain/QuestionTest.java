package com.youthhousing.consultation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class QuestionTest {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

    static void assertValidation(Runnable call, String field) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(ErrorCode.CONSULTATION_VALIDATION);
                    assertThat(e.fields()).extracting("field").containsExactly(field);
                });
    }

    @Test
    void 날짜_답은_YYYY_MM_DD로_저장한다() {
        Question q = QuestionPlanner.question(FactKey.SENIOR_MORTGAGE_DATE);

        assertThat(q.toAnswer(" 2023-05-10 ", false, TODAY)).isEqualTo(FactAnswer.known("2023-05-10"));
    }

    @Test
    void 날짜_형식이_틀리거나_미래면_400() {
        Question q = QuestionPlanner.question(FactKey.SENIOR_MORTGAGE_DATE);

        assertValidation(() -> q.toAnswer("2023/05/10", false, TODAY), "value");
        assertValidation(() -> q.toAnswer("2026-12-18", false, TODAY), "value");
    }

    @Test
    void 퇴거일은_미래도_되지만_모름은_안_된다() {
        Question q = QuestionPlanner.question(FactKey.MOVE_OUT_DATE);

        assertThat(q.toAnswer("2027-03-01", false, TODAY)).isEqualTo(FactAnswer.known("2027-03-01"));
        assertValidation(() -> q.toAnswer(null, true, TODAY), "unknown");
    }

    @Test
    void 선택_답은_선택지_값만_받는다() {
        Question q = QuestionPlanner.question(FactKey.SENIOR_RIGHTS);

        assertThat(q.toAnswer("EXISTS", false, TODAY)).isEqualTo(FactAnswer.known("EXISTS"));
        assertValidation(() -> q.toAnswer("MAYBE", false, TODAY), "value");
        assertValidation(() -> q.toAnswer(" ", false, TODAY), "value");
    }

    @Test
    void 모름은_값_없이_UNKNOWN으로_저장한다() {
        assertThat(QuestionPlanner.question(FactKey.DEPOSIT_INSURANCE).toAnswer("JOINED", true, TODAY))
                .isEqualTo(FactAnswer.unknown());
    }
}
