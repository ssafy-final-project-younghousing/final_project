package com.youthhousing.consultation.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.CitationVerifier;
import com.youthhousing.consultation.domain.ConditionStatus;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactSheet;
import com.youthhousing.consultation.domain.Fixtures;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.domain.SourceType;
import com.youthhousing.consultation.domain.UserFacts;
import java.util.List;
import org.junit.jupiter.api.Test;

class RuleBasedConsultationAnalyzerTest {

    static final List<SourceChunk> SOURCES = List.of(
            new SourceChunk(1L, SourceType.LAW, "주택임대차보호법 제3조(대항력 등)", "제3조 제1항", "2026-01-02", "https://www.law.go.kr/",
                    "임대차는 그 등기(登記)가 없는 경우에도 임차인(賃借人)이 주택의 인도(引渡)와 주민등록을 마친 때에는 그 다음 날부터 제삼자에 대하여 효력이 생긴다."),
            new SourceChunk(3L, SourceType.LAW, "주택임대차보호법 제4조(임대차기간 등)", "제4조 제2항", "2026-01-02", "https://www.law.go.kr/",
                    "임대차기간이 끝난 경우에도 임차인이 보증금을 반환받을 때까지는 임대차관계가 존속되는 것으로 본다."));

    final RuleBasedConsultationAnalyzer analyzer = new RuleBasedConsultationAnalyzer();

    static AnalysisInput input(UserFacts user) {
        FactSheet sheet = new FactSheet(Fixtures.leaseWithChecks(), user);  // 전입·확정일자 2025-01-02
        return new AnalysisInput(21L, 2, 11L, 48_000_000L, 8_000_000L, sheet.entries());
    }

    static UserFacts facts(String rights, String mortgage, String insurance) {
        UserFacts user = Fixtures.startedWith("2026-12-31")
                .with(FactKey.SENIOR_RIGHTS, rights == null ? FactAnswer.unknown() : FactAnswer.known(rights))
                .with(FactKey.DEPOSIT_INSURANCE, insurance == null ? FactAnswer.unknown() : FactAnswer.known(insurance));
        if (!"NONE".equals(rights)) {
            user = user.with(FactKey.SENIOR_MORTGAGE_DATE, mortgage == null ? FactAnswer.unknown() : FactAnswer.known(mortgage));
        }
        return user;
    }

    static ConditionStatus seniority(AnalyzerOutput output) {
        return output.conditions().stream().filter(c -> c.description().contains("선순위")).map(Condition::status)
                .findFirst().orElseThrow();
    }

    @Test
    void 선순위_권리가_없고_대항요건과_확정일자가_있으면_청구_가능() {
        AnalyzerOutput output = analyzer.analyze(input(facts("NONE", null, "NOT_JOINED")), SOURCES);

        assertThat(output.judgement()).isEqualTo(Judgement.CLAIMABLE);
        assertThat(seniority(output)).isEqualTo(ConditionStatus.MET);
    }

    @Test
    void 근저당이_내_순위_기준일보다_먼저면_선순위에서_밀리고_보증도_없으면_청구가_어렵다() {
        // 전입 2025-01-02 → 대항력 2025-01-03, 확정일자 2025-01-02 → 순위 기준일 2025-01-03. 전입 당일 근저당은 앞선다
        AnalyzerOutput output = analyzer.analyze(input(facts("EXISTS", "2025-01-02", "NOT_JOINED")), SOURCES);

        assertThat(seniority(output)).isEqualTo(ConditionStatus.NOT_MET);
        assertThat(output.judgement()).isEqualTo(Judgement.DIFFICULT);
    }

    @Test
    void 근저당이_순위_기준일과_같은_날이면_접수_시각을_확인해야_해서_단정하지_않는다() {
        AnalyzerOutput output = analyzer.analyze(input(facts("EXISTS", "2025-01-03", "NOT_JOINED")), SOURCES);

        assertThat(seniority(output)).isEqualTo(ConditionStatus.UNKNOWN);
        assertThat(output.judgement()).isNotEqualTo(Judgement.CLAIMABLE);
    }

    @Test
    void 전입신고가_안_되는_집이면_대항력이_없고_보증도_없으면_청구가_어렵다() {
        UserFacts user = facts("NONE", null, "NOT_JOINED").with(FactKey.BUILDING_STATUS, FactAnswer.known("NO_MOVE_IN"));

        AnalyzerOutput output = analyzer.analyze(input(user), SOURCES);

        assertThat(output.judgement()).isEqualTo(Judgement.DIFFICULT);
        assertThat(output.conditions()).filteredOn(c -> c.description().contains("주거용"))
                .extracting(Condition::status).containsExactly(ConditionStatus.NOT_MET);
    }

    @Test
    void 위반건축물이면_법_적용_범위를_확인해야_해서_청구_가능으로_단정하지_않는다() {
        UserFacts user = facts("NONE", null, "NOT_JOINED").with(FactKey.BUILDING_STATUS, FactAnswer.known("VIOLATION"));

        AnalyzerOutput output = analyzer.analyze(input(user), SOURCES);

        assertThat(output.judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
        assertThat(output.pendingChecks()).extracting("evidenceDocument").contains("건축물대장");
    }

    @Test
    void 근저당이_나중이면_선순위_충족() {
        AnalyzerOutput output = analyzer.analyze(input(facts("EXISTS", "2025-01-04", "NOT_JOINED")), SOURCES);

        assertThat(seniority(output)).isEqualTo(ConditionStatus.MET);
        assertThat(output.judgement()).isEqualTo(Judgement.CLAIMABLE);
    }

    @Test
    void 모르는_사실이_있으면_추가_확인_필요와_확인_자료를_돌려준다() {
        AnalyzerOutput output = analyzer.analyze(input(facts(null, null, null)), SOURCES);

        assertThat(output.judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
        assertThat(output.pendingChecks()).extracting("evidenceDocument").contains("등기사항증명서", "보증서");
    }

    @Test
    void 인용은_원문_그대로라_서버_검증을_통과하고_없는_조문은_인용하지_않는다() {
        AnalyzerOutput output = analyzer.analyze(input(facts("NONE", null, "JOINED")), SOURCES);

        var verified = CitationVerifier.verify(output, SOURCES, 8_000_000L).orElseThrow();
        assertThat(verified.citations()).extracting("chunkId").containsExactly(1L, 3L);  // 제3조의3은 SOURCES에 없음
        assertThat(verified.result().procedures()).extracting("title").contains("HUG 보증이행 청구");
    }
}
