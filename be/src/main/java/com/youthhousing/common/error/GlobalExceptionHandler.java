package com.youthhousing.common.error;

import com.youthhousing.common.api.ApiFieldError;
import com.youthhousing.common.api.ErrorEnvelope;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.HandlerMethod;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 모든 예외를 오류 봉투 {@code { "error": {...} }}로 바꾼다. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorEnvelope> handleBusiness(BusinessException e) {
        return respond(e.errorCode(), e.fields());
    }

    /** {@code @Valid @RequestBody} 검증 실패 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorEnvelope> handleBodyValidation(MethodArgumentNotValidException e, HandlerMethod handler) {
        List<ApiFieldError> fields = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiFieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return respond(validationCode(handler), fields);
    }

    /**
     * 경로 변수·헤더에 붙인 제약(@Positive, @Size 등) 검증 실패.
     * 메서드에 이런 제약이 하나라도 있으면 @Valid @RequestBody 오류도 이 예외로 온다 (ParameterErrors).
     * 그때는 파라미터 이름(request)이 아니라 본문의 필드 이름(amount 등)을 돌려준다.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorEnvelope> handleParameterValidation(HandlerMethodValidationException e, HandlerMethod handler) {
        List<ApiFieldError> fields = e.getParameterValidationResults().stream()
                .flatMap(result -> result instanceof ParameterErrors errors
                        ? errors.getFieldErrors().stream()
                                .map(fe -> new ApiFieldError(fe.getField(), fe.getDefaultMessage()))
                        : result.getResolvableErrors().stream()
                                .map(error -> new ApiFieldError(parameterName(result.getMethodParameter()), error.getDefaultMessage())))
                .toList();
        return respond(validationCode(handler), fields);
    }

    /** 숫자 자리에 문자, 없는 enum 값 등 경로 변수 변환 실패 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorEnvelope> handleTypeMismatch(MethodArgumentTypeMismatchException e, HandlerMethod handler) {
        return respond(validationCode(handler), List.of(new ApiFieldError(e.getName(), "허용되지 않는 값입니다.")));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorEnvelope> handleMissingHeader(MissingRequestHeaderException e, HandlerMethod handler) {
        return respond(validationCode(handler), List.of(new ApiFieldError(e.getHeaderName(), "필수 헤더입니다.")));
    }

    /** 필수 query 누락도 예기치 않은 500 대신 입력 오류로 돌려준다. */
    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorEnvelope> handleMissingQuery(
            org.springframework.web.bind.MissingServletRequestParameterException e, HandlerMethod handler) {
        return respond(validationCode(handler), List.of(new ApiFieldError(e.getParameterName(), "필수 쿼리입니다.")));
    }

    /** JSON 문법 오류, 날짜 형식 오류 등 본문을 읽지 못함 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorEnvelope> handleUnreadable(HttpMessageNotReadableException e, HandlerMethod handler) {
        return respond(validationCode(handler), List.of(new ApiFieldError("body", "요청 본문 형식이 올바르지 않습니다. 날짜는 YYYY-MM-DD입니다.")));
    }

    /** DB에 연결할 수 없음 (트랜잭션 시작 실패, 커넥션 풀 고갈 등) */
    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
    public ResponseEntity<ErrorEnvelope> handleDatabaseUnavailable(Exception e) {
        log.error("Database unavailable", e);
        return respond(ErrorCode.SERVICE_UNAVAILABLE, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorEnvelope> handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return respond(ErrorCode.INTERNAL_ERROR, List.of());
    }

    private static ResponseEntity<ErrorEnvelope> respond(ErrorCode code, List<ApiFieldError> fields) {
        return ResponseEntity.status(code.status())
                .body(ErrorEnvelope.of(code.name(), code.defaultMessage(), fields));
    }

    private static ErrorCode validationCode(HandlerMethod handler) {
        if (handler == null) {
            return ErrorCode.INVALID_REQUEST;
        }
        ValidationErrorCode onMethod = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), ValidationErrorCode.class);
        if (onMethod != null) {
            return onMethod.value();
        }
        ValidationErrorCode onType = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), ValidationErrorCode.class);
        return onType != null ? onType.value() : ErrorCode.INVALID_REQUEST;
    }

    private static String parameterName(org.springframework.core.MethodParameter parameter) {
        RequestHeader header = parameter.getParameterAnnotation(RequestHeader.class);
        if (header != null && !header.value().isEmpty()) {
            return header.value();
        }
        return parameter.getParameterName();
    }
}
