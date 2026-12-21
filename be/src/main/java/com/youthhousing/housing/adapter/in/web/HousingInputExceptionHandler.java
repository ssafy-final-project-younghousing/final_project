package com.youthhousing.housing.adapter.in.web;

import com.youthhousing.common.api.ErrorEnvelope;

import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import jakarta.servlet.http.HttpServletRequest;

@Order(-1)
@RestControllerAdvice(basePackages = "com.youthhousing.housing.adapter.in.web")
public class HousingInputExceptionHandler {
    @ExceptionHandler({IllegalArgumentException.class, ArithmeticException.class})
    ResponseEntity<ErrorEnvelope> invalidInput(RuntimeException e, HttpServletRequest request) {
        boolean reference = request.getRequestURI().contains("/reference/");
        boolean expense = request.getRequestURI().contains("/expenses");
        return ResponseEntity.badRequest()
            .body(
                ErrorEnvelope.of(
                    reference ? "REFERENCE_FILTER_INVALID" : expense ? "EXPENSE_INPUT_INVALID" : "INVALID_REQUEST",
                    reference ? "참고 자료의 조회 조건을 확인해 주세요." : "입력 조건과 금액 범위를 확인해 주세요.", List.of()));
    }
}
