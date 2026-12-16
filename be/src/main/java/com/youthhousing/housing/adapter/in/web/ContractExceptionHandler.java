package com.youthhousing.housing.adapter.in.web;

import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.housing.application.exception.FeatureNotImplementedException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.youthhousing.housing.adapter.in.web")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ContractExceptionHandler {
    @ExceptionHandler(FeatureNotImplementedException.class)
    public ResponseEntity<ErrorEnvelope> unimplemented(FeatureNotImplementedException exception) {
        return ResponseEntity.status(503)
                .body(
                        ErrorEnvelope.of(
                                "SERVICE_UNAVAILABLE",
                                exception.getMessage(),
                                java.util.List.of()));
    }
}
