package com.youthhousing.consultation.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactSheet;
import com.youthhousing.consultation.domain.Fixtures;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.SourceChunk;
import com.youthhousing.consultation.domain.SourceType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 모델 호출 없이 프롬프트와 응답 변환만 확인한다 */
class OllamaConsultationAnalyzerTest {

    @Test
    void 모델이_모르는_enum_값이나_필드를_내도_그_값만_null로_받는다() {
        String modelJson = """
                {"judgement": "CLAIMABLE", "summary": "요약", "usedFactKeys": ["REMAINING", "SENARIUM"],
                 "conditions": [{"description": "대항력", "status": "PARTIAL", "factKeys": ["MOVE_IN_REPORT_DATE", "SENARIUM"], "citationIds": [1]},
                                {"description": "선순위", "status": "UNKNOWN", "factKeys": null}],
                 "procedures": [{"order": null, "title": "반환 요청", "documents": "임대차계약서"}],
                 "extra": "무시", "citations": [{"chunkId": 1, "quotedText": "그 다음 날부터"}, {"chunkId": null, "quotedText": "x"}]}
                """;

        AnalyzerOutput output = OllamaConsultationAnalyzer.OUTPUT.convert(modelJson);

        assertThat(output.judgement()).isEqualTo(Judgement.CLAIMABLE);
        assertThat(output.usedFactKeys()).containsExactly(FactKey.REMAINING, null);
        assertThat(output.conditions().getFirst().status()).isNull();  // CitationVerifier가 UNKNOWN으로 바꾼다
        assertThat(output.conditions().getFirst().factKeys()).containsExactly(FactKey.MOVE_IN_REPORT_DATE);
        assertThat(output.conditions().get(1).factKeys()).isEmpty();
        assertThat(output.conditions().get(1).citationIds()).isEmpty();
        assertThat(output.procedures().getFirst().order()).isZero();
        assertThat(output.procedures().getFirst().documents()).containsExactly("임대차계약서");
        assertThat(output.citations()).extracting(AnalyzerOutput.CitationDraft::chunkId).containsExactly(1L, 0L);
    }

    @Test
    void 프롬프트에_사실과_근거_원문을_chunkId와_함께_넣고_중괄호를_쓰지_않는다() {
        FactSheet sheet = new FactSheet(Fixtures.leaseWithChecks(), Fixtures.startedWith("2026-12-31"));
        AnalysisInput input = new AnalysisInput(21L, 0, 11L, 48_000_000L, 8_000_000L, sheet.entries());
        SourceChunk chunk = new SourceChunk(101L, SourceType.LAW, "주택임대차보호법 제4조(임대차기간 등)", "제4조 제2항",
                "2026-01-02", "https://www.law.go.kr/", "임대차기간이 끝난 경우에도 임대차관계가 존속되는 것으로 본다.");

        String prompt = OllamaConsultationAnalyzer.userPrompt(input, List.of(chunk));

        assertThat(prompt).contains("REMAINING (미반환액): 8000000 / 상태 KNOWN")
                .contains("SENIOR_RIGHTS (등기상 선순위 권리): - / 상태 MISSING")
                .contains("chunkId 101 | LAW | 주택임대차보호법 제4조(임대차기간 등)")
                .doesNotContain("{").doesNotContain("}");
        assertThat(OllamaConsultationAnalyzer.SYSTEM_PROMPT).doesNotContain("{").doesNotContain("}");
    }

    @Test
    void 모델_버전은_연결에_따라_로컬_모델_이름_또는_gms_접두사를_남긴다() {
        assertThat(OllamaConsultationAnalyzer.modelName("ollama", "deposit-consult", "gpt-4o-mini"))
                .isEqualTo("deposit-consult");
        assertThat(OllamaConsultationAnalyzer.modelName("openai", "deposit-consult", "gpt-4o-mini"))
                .isEqualTo("gms:gpt-4o-mini");
    }
}
