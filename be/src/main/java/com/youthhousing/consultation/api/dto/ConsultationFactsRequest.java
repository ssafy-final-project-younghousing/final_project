package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.DepositInsurance;
import com.youthhousing.consultation.domain.SeniorRights;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

/** 프로필에서 저장한 상담 정보를 수정할 때 사용한다. 계약 값은 서버에서 읽는다. */
public record ConsultationFactsRequest(
    @NotNull @PositiveOrZero Integer revision,
    @NotNull LocalDate moveOutDate,
    SeniorRights seniorRights,
    DepositInsurance depositInsurance) {
}
