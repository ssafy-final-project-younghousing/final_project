package com.youthhousing.consultation.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 질문을 전달한다. history는 구버전 호환 필드이며 모델 맥락은 서버 저장 대화를 사용한다. */
public record ConsultationMessageRequest(
    @NotBlank @Size(min = 2, max = 1000) String question,
    @Size(max = 6) List<@Valid Turn> history) {

    public ConsultationMessageRequest {
        question = question == null ? null : question.strip();
        history = history == null ? List.of() : List.copyOf(history);
    }

    public record Turn(
        @NotBlank @Pattern(regexp = "USER|ASSISTANT") String role,
        @NotBlank @Size(max = 2000) String content) {
    }
}
