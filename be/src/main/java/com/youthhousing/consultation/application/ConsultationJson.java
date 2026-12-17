package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AnalysisResult;
import com.youthhousing.consultation.domain.FactAnswer;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.UserFacts;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** JSON 컬럼(consultation_case.facts, ai_analysis.input_snapshot·result) 변환. DB에는 문자열로 넣고 읽는다 */
@Component
public class ConsultationJson {

    private static final TypeReference<Map<FactKey, FactAnswer>> FACTS = new TypeReference<>() {
    };

    private final JsonMapper jsonMapper;

    public ConsultationJson(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String writeFacts(UserFacts facts) {
        return jsonMapper.writeValueAsString(facts.asMap());
    }

    public UserFacts readFacts(String json) {
        return UserFacts.of(jsonMapper.readValue(json, FACTS));
    }

    public AnalysisResult readResult(String json) {
        return jsonMapper.readValue(json, AnalysisResult.class);
    }

    public String write(Object value) {
        return jsonMapper.writeValueAsString(value);
    }
}
