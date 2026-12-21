package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.homecard.GroundedNumbers;
import com.youthhousing.housing.application.result.homecard.HousingAnswer;
import com.youthhousing.housing.application.result.homecard.HousingAnswerStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 선택한 집의 AI 주거비 분석에서 장점·주의점·계약 전 체크리스트를 반환합니다. */
@Schema(name = "HousingAnalysisResponse")
public record HousingAnalysisResponse(
    Long logId,
    HousingAnswerStatus status,
    List<String> pros,
    List<String> cautions,
    List<String> preContractChecklist,
    GroundedNumbers groundedNumbers,
    String disclaimer,
    String reason,
    Integer sampleCount) {

    public static HousingAnalysisResponse from(HousingAnswer result) {
        return new HousingAnalysisResponse(
            result.logId(),
            result.status(),
            result.pros(),
            result.cautions(),
            result.preContractChecklist(),
            result.groundedNumbers(),
            result.disclaimer(),
            result.reason(),
            result.sampleCount());
    }
}
