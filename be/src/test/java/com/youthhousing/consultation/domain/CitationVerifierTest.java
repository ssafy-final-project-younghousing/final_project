package com.youthhousing.consultation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalysisResult.PrecedentComparison;
import com.youthhousing.consultation.domain.AnalysisResult.Procedure;
import com.youthhousing.consultation.domain.AnalyzerOutput.CitationDraft;
import java.util.List;
import org.junit.jupiter.api.Test;

class CitationVerifierTest {

    static final SourceChunk ARTICLE_3 = new SourceChunk(101L, SourceType.LAW, "주택임대차보호법 제3조(대항력 등)", "제3조 제1항",
            "2026-01-02", "https://www.law.go.kr/",
            "임대차는 그 등기(登記)가 없는 경우에도 임차인(賃借人)이 주택의 인도(引渡)와 주민등록을 마친 때에는 그 다음 날부터 제삼자에 대하여 효력이 생긴다.");
    static final SourceChunk PRECEDENT = new SourceChunk(201L, SourceType.PRECEDENT, "대법원 판례", "판결 요지",
            "2020-01-01", "https://www.law.go.kr/", "임차인이 대항요건을 갖춘 날 근저당권이 설정된 경우 그 순위는 근저당권이 앞선다.");

    static AnalyzerOutput output(Judgement judgement, List<Condition> conditions, List<CitationDraft> citations) {
        return new AnalyzerOutput(judgement, " 요약 ", List.of(FactKey.REMAINING),
                conditions,
                List.of(new Procedure(5, "반환 요청", "서면으로", List.of("계약서"), List.of(101L, 999L))),
                List.of(new PrecedentComparison(201L, "날짜가 다름"), new PrecedentComparison(101L, "법령은 비교 대상 아님")),
                List.of(), citations);
    }

    static Condition condition(ConditionStatus status, Long... citationIds) {
        return new Condition("대항력", status, List.of(FactKey.MOVE_IN_REPORT_DATE), List.of(citationIds));
    }

    @Test
    void 원문에_그대로_있는_인용만_남기고_공백_차이는_무시한다() {
        var verified = CitationVerifier.verify(output(Judgement.CLAIMABLE, List.of(condition(ConditionStatus.MET, 101L)),
                List.of(new CitationDraft(101L, "주택의 인도(引渡)와  주민등록을\n마친 때에는"),
                        new CitationDraft(201L, "근저당권이 설정되면 임차인이 항상 진다"))),   // 원문에 없음
                List.of(ARTICLE_3, PRECEDENT), 8_000_000L).orElseThrow();

        assertThat(verified.citations()).extracting(CitationDraft::chunkId).containsExactly(101L);
        assertThat(verified.result().precedentComparisons()).isEmpty();  // 201이 버려졌으므로
    }

    @Test
    void 검색하지_않은_원문이나_너무_짧은_인용은_인정하지_않아_결과가_없다() {
        var none = CitationVerifier.verify(output(Judgement.CLAIMABLE, List.of(),
                        List.of(new CitationDraft(101L, "임차인"), new CitationDraft(555L, "임대차는 그 등기(登記)가 없는 경우에도"))),
                List.of(ARTICLE_3), 8_000_000L);

        assertThat(none).isEmpty();
    }

    @Test
    void 버려진_인용을_가리키는_ID를_지우고_절차_번호를_1부터_다시_매긴다() {
        var verified = CitationVerifier.verify(output(Judgement.DIFFICULT, List.of(condition(ConditionStatus.NOT_MET, 101L, 999L)),
                List.of(new CitationDraft(101L, "그 다음 날부터 제삼자에 대하여 효력이 생긴다"),
                        new CitationDraft(201L, "근저당권이 설정된 경우 그 순위는"))),
                List.of(ARTICLE_3, PRECEDENT), 8_000_000L).orElseThrow();

        assertThat(verified.result().conditions().getFirst().citationIds()).containsExactly(101L);
        assertThat(verified.result().procedures().getFirst())
                .extracting(Procedure::order, Procedure::citationIds)
                .containsExactly(1, List.of(101L));
        assertThat(verified.result().precedentComparisons()).extracting(PrecedentComparison::citationId).containsExactly(201L);
    }

    @Test
    void 충족된_조건이_없는데_청구_가능이면_추가_확인_필요로_낮춘다() {
        var verified = CitationVerifier.verify(output(Judgement.CLAIMABLE, List.of(condition(ConditionStatus.UNKNOWN, 101L)),
                List.of(new CitationDraft(101L, "그 다음 날부터 제삼자에 대하여 효력이 생긴다"))),
                List.of(ARTICLE_3), 8_000_000L).orElseThrow();

        assertThat(verified.result().judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
    }

    @Test
    void 미반환액과_면책_문구는_서버가_넣고_빈_값은_안전하게_채운다() {
        AnalyzerOutput sparse = new AnalyzerOutput(null, null, null, null, null, null, null,
                List.of(new CitationDraft(101L, "그 다음 날부터 제삼자에 대하여 효력이 생긴다")));

        AnalysisResult result = CitationVerifier.verify(sparse, List.of(ARTICLE_3), 8_000_000L).orElseThrow().result();

        assertThat(result.judgement()).isEqualTo(Judgement.NEEDS_MORE_INFO);
        assertThat(result.remaining()).isEqualTo(8_000_000L);
        assertThat(result.disclaimer()).isEqualTo(AnalysisResult.DISCLAIMER);
        assertThat(result.summary()).isEmpty();
        assertThat(result.conditions()).isEmpty();
    }
}
