package com.youthhousing.housing.adapter.in.web.homecard.dto.response;

import com.youthhousing.housing.application.result.homecard.GroundedNumbers;
import com.youthhousing.housing.application.result.homecard.HousingAnswer;
import com.youthhousing.housing.application.result.homecard.HousingAnswerStatus;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** HTTP 응답 DTO입니다. 유스케이스 결과를 웹 경계에서 변환합니다. */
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
