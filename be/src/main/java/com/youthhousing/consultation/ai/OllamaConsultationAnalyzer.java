package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.application.ConsultationAnalyzer;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.FactEntry;
import com.youthhousing.consultation.domain.SourceChunk;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spring AI + Ollama 분석기 (DEC-46). 구조화 출력: BeanOutputConverter가 응답 형식(JSON 스키마)을 프롬프트에 붙이고
 * 모델 응답 JSON을 레코드로 바꾼다. 결과는 초안이며 서버가 인용을 다시 검증한다.
 * <p>
 * 변환은 관대하게 한다: 모델이 enum에 없는 값(예 FactKey "SENARIUM"), 모르는 필드, 숫자 자리의 null을 내도
 * 응답 전체를 버리지 않고 그 값만 null·0으로 받는다. 그런 값은 {@link com.youthhousing.consultation.domain.CitationVerifier}가 걸러낸다.
 * <p>
 * 프롬프트에 중괄호를 쓰지 않는다: Spring AI 템플릿 변수 문법과 겹친다.
 */
@Component
@ConditionalOnProperty(prefix = "consultation", name = "analyzer", havingValue = "ollama", matchIfMissing = true)
public class OllamaConsultationAnalyzer implements ConsultationAnalyzer {

    static final String SYSTEM_PROMPT = """
            당신은 한국 주택임대차 보증금 반환 상담을 돕는 보조자입니다. 법률 자문이 아니라 정보 정리를 합니다.
            규칙:
            1. 아래 [사실]과 [근거 원문]만 사용합니다. 근거 원문에 없는 법 조문이나 판례를 지어내지 않습니다.
            2. citations의 quotedText는 근거 원문 content에서 글자 그대로 복사한 연속된 구절이어야 합니다. 요약하거나 고치지 않습니다.
               chunkId는 그 구절이 있는 근거 원문의 번호입니다.
            3. 상태가 UNKNOWN 또는 MISSING인 사실로 결론을 단정하지 않습니다. 그 조건은 status를 UNKNOWN으로 두고
               pendingChecks에 확인할 사항과 확인 자료를 적습니다.
            4. judgement는 CLAIMABLE(보호 요건이 확인되어 회수 가능성이 높음), DIFFICULT(확인된 사실상 회수가 어려움),
               NEEDS_MORE_INFO(판단에 필요한 사실이 부족함) 중 하나입니다.
            5. procedures는 회수 절차를 순서대로, 각 단계의 준비 서류와 함께 적습니다. 근거가 있으면 citationIds에 chunkId를 넣습니다.
            6. precedentComparisons는 근거 원문 중 판례(PRECEDENT)가 있을 때만 사용자 상황과의 차이를 적습니다.
            7. 모든 설명은 한국어로, 사용자가 이해하기 쉬운 문장으로 씁니다. 금액 계산은 하지 않습니다(서버가 계산합니다).
            """;

    /** 모델 출력용 관대한 변환기. 스레드 안전하므로 하나를 재사용한다 */
    static final BeanOutputConverter<AnalyzerOutput> OUTPUT = new BeanOutputConverter<>(AnalyzerOutput.class,
            JsonMapper.builder()
                    .enable(EnumFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
                    .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)   // Jackson 3 기본값은 켜짐
                    .enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY)    // 목록 대신 값 하나를 보내도 받는다
                    .build());

    private final ChatClient chatClient;
    private final String model;

    public OllamaConsultationAnalyzer(ChatClient.Builder builder,
                                      @Value("${spring.ai.ollama.chat.options.model:unknown}") String model) {
        this.chatClient = builder.build();
        this.model = model;
    }

    @Override
    public AnalyzerOutput analyze(AnalysisInput input, List<SourceChunk> sources) {
        AnalyzerOutput output = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(userPrompt(input, sources))
                .call()
                .entity(OUTPUT);
        if (output == null) {
            throw new IllegalStateException("model returned no analysis");
        }
        return output;
    }

    @Override
    public String modelVersion() {
        return model;
    }

    static String userPrompt(AnalysisInput input, List<SourceChunk> sources) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("[사실]\n");
        for (FactEntry fact : input.facts()) {
            prompt.append("- ").append(fact.key()).append(" (").append(fact.label()).append("): ")
                    .append(fact.value() == null ? "-" : fact.value())
                    .append(" / 상태 ").append(fact.state())
                    .append(" / 출처 ").append(fact.source()).append('\n');
        }
        prompt.append("\n[근거 원문]\n");
        for (SourceChunk source : sources) {
            prompt.append("chunkId ").append(source.chunkId())
                    .append(" | ").append(source.sourceType())
                    .append(" | ").append(source.title())
                    .append(" | ").append(source.locator())
                    .append(" | 기준 ").append(source.sourceVersion()).append('\n')
                    .append("content: ").append(source.content()).append("\n\n");
        }
        prompt.append("위 사실과 근거 원문으로 보증금 회수 가능성을 분석해 주세요.");
        return prompt.toString();
    }
}
