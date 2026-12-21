package com.youthhousing.consultation.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 현재 탭의 최근 대화를 전달한다. 대화는 검증된 계약 사실을 덮어쓰지 않는다. */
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
