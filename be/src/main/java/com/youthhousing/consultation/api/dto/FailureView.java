package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.FailureCode;
import io.swagger.v3.oas.annotations.media.Schema;

/** FAILED일 때 사유. 재분석(POST /api/consultations/{caseId}/analyses)으로 다시 시도한다 */
@Schema(name = "ConsultationFailure", requiredProperties = {"code", "message"})
public record FailureView(FailureCode code, String message) {

    public static FailureView of(FailureCode code) {
        return new FailureView(code, code.message());
    }
}
