package com.youthhousing.refund.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.error.ValidationErrorCode;
import com.youthhousing.refund.api.dto.RefundCreateRequest;
import com.youthhousing.refund.api.dto.RefundResult;
import com.youthhousing.refund.application.RefundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 4 · 보증금 반환 기록 API (화면 B-07). 설계 원본은 static/openapi/feat3-feat4.yaml의 Refunds 태그. */
@Tag(name = "Refunds", description = """
        **Feature 4 · 보증금 반환 기록** (화면 B-07). 입금 한 건이 한 행이며, 반환 누계와 미반환액은 서버만 계산합니다 (DEC-28).""")
@ValidationErrorCode(ErrorCode.REFUND_VALIDATION)
@RestController
@RequestMapping("/api/leases/{leaseId}/refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @Operation(operationId = "createRefund", summary = "반환금 기록 (B-07)", description = """
            받은 반환금 한 건을 기록하고 반환 누계와 미반환액을 돌려줍니다.
            - **Idempotency-Key 필수** (DEC-29). fe가 화면에서 UUID를 만들어 재전송할 때 같은 값을 씁니다.
              같은 키 + 같은 본문이면 처음 기록의 refundId와 현재 누계를 201로 돌려주고, 같은 키 + 다른 본문이면 409 IDEMPOTENCY_CONFLICT.
            - 서버는 계약 행을 잠근 뒤(SELECT … FOR UPDATE) 미반환액을 검증합니다. 금액이 미반환액보다 크면 400 REFUND_EXCEEDS_REMAINING (OQ-09).
            - paidOn은 오늘(한국 날짜) 이후일 수 없습니다.""")
    @ApiResponse(responseCode = "201", description = "기록 성공 (같은 키·본문 재전송도 201)")
    @ApiResponse(responseCode = "400", description = "REFUND_VALIDATION(금액 0 이하, 미래 날짜, Idempotency-Key 없음) 또는 REFUND_EXCEEDS_REMAINING",
            content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND (타인 소유·삭제됨·없음)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "IDEMPOTENCY_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping
    public ResponseEntity<ApiEnvelope<RefundResult>> create(
            @AuthUserId Long userId,
            @Parameter(description = "계약 ID (lease.lease_id)") @PathVariable @Positive Long leaseId,
            @Parameter(in = ParameterIn.HEADER, required = true,
                    description = "중복 기록 방지 키 (UUID 권장, 최대 80자, 필수). refund.request_key에 저장합니다.",
                    example = "b7e1c2d4-3f5a-4e6b-8c9d-0a1b2c3d4e5f")
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody RefundCreateRequest request) {
        RefundResult result = refundService.create(userId, leaseId, idempotencyKey, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiEnvelope.ok(result));
    }

    @Operation(operationId = "deleteRefund", summary = "반환 기록 삭제 (오입력)", description = """
            잘못 기록한 반환금 한 건을 지웁니다(물리 삭제). 계약 행을 잠근 상태에서 처리하며, 이후 미반환액은 다시 계산됩니다.
            이미 끝난 상담 결과는 당시 값(input_snapshot)을 유지하므로, 새 금액으로 판단하려면 재분석을 요청합니다.
            같은 Idempotency-Key로 기록했던 요청을 다시 보내면 새 기록으로 저장됩니다.""")
    @ApiResponse(responseCode = "204", description = "삭제 완료")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND 또는 REFUND_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @DeleteMapping("/{refundId}")
    public ResponseEntity<Void> delete(
            @AuthUserId Long userId,
            @Parameter(description = "계약 ID (lease.lease_id)") @PathVariable @Positive Long leaseId,
            @Parameter(description = "반환 기록 ID (refund.refund_id)") @PathVariable @Positive Long refundId) {
        refundService.delete(userId, leaseId, refundId);
        return ResponseEntity.noContent().build();
    }
}
