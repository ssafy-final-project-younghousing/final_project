package com.youthhousing.consultation.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 추가 질문 하나 (OpenAPI Question). questionId는 답을 받을 사실 항목이다.
 *
 * @param notAfterToday DATE 질문에서 오늘(한국 날짜) 이후를 거부할지. 퇴거일만 미래(예정일)를 허용한다. 응답 JSON에는 넣지 않는다
 */
public record Question(FactKey questionId, String text, AnswerType answerType, List<Option> options,
                       String evidenceDocument, boolean allowUnknown, @JsonIgnore boolean notAfterToday) {

    public enum AnswerType { DATE, CHOICE }

    public record Option(String value, String label) {
    }

    public Question {
        options = List.copyOf(options);
    }

    /**
     * 답변을 검증해 저장할 사실로 바꾼다. 형식이 틀리면 400 CONSULTATION_VALIDATION.
     *
     * @param today 한국 날짜 기준 오늘
     */
    public FactAnswer toAnswer(String value, boolean unknown, LocalDate today) {
        if (unknown) {
            if (!allowUnknown) {
                throw BusinessException.field(ErrorCode.CONSULTATION_VALIDATION, "unknown", "이 질문은 \"모름\"을 선택할 수 없습니다.");
            }
            return FactAnswer.unknown();
        }
        if (value == null || value.isBlank()) {
            throw BusinessException.field(ErrorCode.CONSULTATION_VALIDATION, "value", "답을 입력하거나 \"모름\"을 선택해 주세요.");
        }
        return switch (answerType) {
            case DATE -> FactAnswer.known(parseDate(value.strip(), today).toString());
            case CHOICE -> FactAnswer.known(requireOption(value.strip()));
        };
    }

    private LocalDate parseDate(String value, LocalDate today) {
        LocalDate date;
        try {
            date = LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw BusinessException.field(ErrorCode.CONSULTATION_VALIDATION, "value", "날짜는 YYYY-MM-DD 형식으로 입력해 주세요.");
        }
        if (notAfterToday && date.isAfter(today)) {
            throw BusinessException.field(ErrorCode.CONSULTATION_VALIDATION, "value", "오늘 이후 날짜는 입력할 수 없습니다.");
        }
        return date;
    }

    private String requireOption(String value) {
        boolean listed = options.stream().anyMatch(option -> option.value().equals(value));
        if (!listed) {
            throw BusinessException.field(ErrorCode.CONSULTATION_VALIDATION, "value", "선택지 중 하나를 골라 주세요.");
        }
        return value;
    }
}
