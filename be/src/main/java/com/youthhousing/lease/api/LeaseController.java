package com.youthhousing.lease.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.api.ItemsResponse;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.error.ValidationErrorCode;
import com.youthhousing.lease.api.dto.LeaseCreateRequest;
import com.youthhousing.lease.api.dto.LeaseDetail;
import com.youthhousing.lease.api.dto.LeasePatchRequest;
import com.youthhousing.lease.api.dto.LeaseSummary;
import com.youthhousing.lease.api.dto.LeaseVersionCreateRequest;
import com.youthhousing.lease.api.dto.LeaseVersionResult;
import com.youthhousing.lease.api.dto.MoveInCheckRequest;
import com.youthhousing.lease.api.dto.MoveInCheckView;
import com.youthhousing.lease.application.LeaseService;
import com.youthhousing.lease.domain.CheckType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 3 · 계약 관리 API (화면 B-01~B-06, B-11, B-12). 설계 원본은 static/openapi/feat3-feat4.yaml의 Leases 태그. */
@Tag(name = "Leases", description = """
        **Feature 3 · 계약 관리** (화면 B-01~B-06, B-11, B-12).
        계약(lease)과 계약 조건 이력(lease_version)을 분리해 저장하고, 현재 조건은 가장 큰 versionNo입니다.
        revision은 계약 조건을 바꿀 때(PATCH, 갱신) 동시 수정을 막는 번호입니다. 초기값은 0입니다.""")
@ValidationErrorCode(ErrorCode.LEASE_VALIDATION)
@RestController
@RequestMapping("/api")
public class LeaseController {

    private final LeaseService leaseService;

    public LeaseController(LeaseService leaseService) {
        this.leaseService = leaseService;
    }

    @Operation(operationId = "listLeasesByHomeCard", summary = "집 카드별 계약 목록 (B-01)", description = """
            집 카드에 연결된 계약을 돌려줍니다. 목록이 비어 있으면 fe는 계약 등록(B-02)으로, 있으면 상세(B-03)로 이동합니다.
            삭제된 계약은 빠집니다. 정렬은 현재 계약 시작일 내림차순입니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공 (계약이 없으면 items: [])")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "HOME_CARD_NOT_FOUND (타인 소유·없음)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/homes/{homeCardId}/leases")
    public ApiEnvelope<ItemsResponse<LeaseSummary>> listByHomeCard(
            @AuthUserId Long userId,
            @Parameter(description = "Feature 1 집 카드 ID (home_card.id)") @PathVariable @Positive Long homeCardId) {
        return ApiEnvelope.ok(new ItemsResponse<>(leaseService.listByHomeCard(userId, homeCardId)));
    }

    @Operation(operationId = "listMyLeases", summary = "내 계약 전체 목록 (B-12)", description = """
            로그인 사용자의 모든 계약을 집 카드와 상관없이 돌려줍니다 ('내 계약' 탭). 삭제된 계약은 빠집니다.
            집 카드가 삭제된 계약도 포함하며, 이때 homeCard.deleted=true입니다. 정렬은 현재 계약 종료일 오름차순(만료가 가까운 순)입니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/leases")
    public ApiEnvelope<ItemsResponse<LeaseSummary>> listMine(@AuthUserId Long userId) {
        return ApiEnvelope.ok(new ItemsResponse<>(leaseService.listMine(userId)));
    }

    @Operation(operationId = "createLease", summary = "계약 등록 (B-02)", description = """
            계약과 첫 조건 이력(versionNo=1)을 한 트랜잭션으로 저장합니다 (DEC-21).
            - 집 카드는 본인 소유이고 삭제되지 않았어야 합니다. 아니면 404 HOME_CARD_NOT_FOUND.
            - 집 카드의 제시 보증금과 계약 보증금은 다른 값으로 저장합니다 (DEC-25).
            - 버튼 중복 클릭으로 계약이 두 건 생기지 않도록 Idempotency-Key를 보내는 것을 권장합니다.
              같은 키 + 같은 본문이면 처음 결과를 201로 다시 돌려주고, 다른 본문이면 409 IDEMPOTENCY_CONFLICT.""")
    @ApiResponse(responseCode = "201", description = "등록 성공 (Location: /api/leases/{leaseId})")
    @ApiResponse(responseCode = "400", description = "LEASE_VALIDATION (종료일 ≤ 시작일, 음수 금액 등)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "HOME_CARD_NOT_FOUND (타인 소유·삭제됨·없음)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "IDEMPOTENCY_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/leases")
    public ResponseEntity<ApiEnvelope<LeaseVersionResult>> create(
            @AuthUserId Long userId,
            @Parameter(in = ParameterIn.HEADER, description = "중복 요청 방지 키 (UUID 권장, 최대 80자)",
                    example = "b7e1c2d4-3f5a-4e6b-8c9d-0a1b2c3d4e5f")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody LeaseCreateRequest request) {
        LeaseVersionResult result = leaseService.create(userId, idempotencyKey, request);
        return ResponseEntity.created(URI.create("/api/leases/" + result.leaseId()))
                .body(ApiEnvelope.ok(result));
    }

    @Operation(operationId = "getLease", summary = "내 계약 상세 (B-03)", description = """
            현재 조건, 조건 이력, 입주 체크, 반환 내역, 반환 누계, 미반환액, revision을 한 번에 돌려줍니다.
            미반환액은 서버가 계산합니다: 현재 deposit − 반환 합계 (DEC-28). fe는 이 값을 그대로 표시합니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND (타인 소유·삭제됨·없음)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/leases/{leaseId}")
    public ApiEnvelope<LeaseDetail> get(
            @AuthUserId Long userId,
            @Parameter(description = "계약 ID (lease.lease_id)") @PathVariable @Positive Long leaseId) {
        return ApiEnvelope.ok(leaseService.get(userId, leaseId));
    }

    @Operation(operationId = "updateCurrentLeaseTerms", summary = "현재 계약 조건 수정 (B-11 · 오타 수정)", description = """
            현재 조건 이력(가장 큰 versionNo)을 새 이력 없이 고칩니다. 실제 갱신은 POST /api/leases/{leaseId}/versions를 씁니다.
            - 보낸 필드만 바꿉니다. revision은 필수이고, 최신이 아니면 409 LEASE_REVISION_CONFLICT.
            - 수정 후에도 종료일 > 시작일이어야 하고, 보증금이 이미 받은 반환 합계보다 작아질 수 없습니다 (400 LEASE_VALIDATION).
            - 현재 이력이 v2 이상이면 시작일은 직전 이력의 종료일보다 늦어야 합니다 (400, field startDate · DEC-51).
            - 성공하면 revision이 1 증가하고, 수정된 상세를 돌려줍니다.""")
    @ApiResponse(responseCode = "200", description = "수정 성공")
    @ApiResponse(responseCode = "400", description = "LEASE_VALIDATION", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "LEASE_REVISION_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PatchMapping("/leases/{leaseId}")
    public ApiEnvelope<LeaseDetail> updateCurrentTerms(
            @AuthUserId Long userId,
            @PathVariable @Positive Long leaseId,
            @Valid @RequestBody LeasePatchRequest request) {
        return ApiEnvelope.ok(leaseService.updateCurrentTerms(userId, leaseId, request));
    }

    @Operation(operationId = "deleteLease", summary = "계약 삭제 (B-06)", description = """
            논리 삭제(deleted_at)와 대기 중인 알림 취소를 한 트랜잭션으로 처리합니다 (DEC-23).
            삭제 후에는 목록·상세·하위 API에서 모두 404 LEASE_NOT_FOUND입니다. 반환 기록과 상담 기록은 지우지 않습니다.""")
    @ApiResponse(responseCode = "204", description = "삭제 완료")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @DeleteMapping("/leases/{leaseId}")
    public ResponseEntity<Void> delete(@AuthUserId Long userId, @PathVariable @Positive Long leaseId) {
        leaseService.delete(userId, leaseId);
        return ResponseEntity.noContent().build();
    }

    @Operation(operationId = "upsertMoveInCheck", summary = "입주 체크 저장 (B-04)", description = """
            입주 절차 한 항목의 확인 날짜를 저장합니다. 항목 하나가 한 행이며, 같은 항목을 다시 보내면 덮어씁니다 (DEC-24).
            저장한 값은 상담 시작 때 사실(facts)로 자동 반영됩니다. revision은 바뀌지 않습니다.""")
    @ApiResponse(responseCode = "200", description = "저장 성공")
    @ApiResponse(responseCode = "400", description = "LEASE_VALIDATION", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PutMapping("/leases/{leaseId}/checks/{checkType}")
    public ApiEnvelope<MoveInCheckView> saveCheck(
            @AuthUserId Long userId,
            @PathVariable @Positive Long leaseId,
            @Parameter(description = "입주 체크 항목") @PathVariable CheckType checkType,
            @Valid @RequestBody MoveInCheckRequest request) {
        return ApiEnvelope.ok(leaseService.saveCheck(userId, leaseId, checkType, request.confirmedDate()));
    }

    @Operation(operationId = "renewLease", summary = "계약 갱신 (B-05 · 3순위)", description = """
            새 계약 조건을 이력으로 추가합니다(versionNo + 1). 새 이력 저장과 기존 대기 알림 취소를 한 트랜잭션으로 처리합니다 (DEC-26).
            이력 기간은 겹치지 않습니다: 시작일은 현재 이력의 종료일보다 늦어야 합니다 (400, field startDate · DEC-51).
            revision이 최신이 아니면 409 LEASE_REVISION_CONFLICT이고, fe는 상세를 다시 조회합니다 (DEC-22).""")
    @ApiResponse(responseCode = "201", description = "갱신 성공")
    @ApiResponse(responseCode = "400", description = "LEASE_VALIDATION (종료일 ≤ 시작일, 직전 이력과 기간 겹침, 보증금 < 반환 합계)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "LEASE_REVISION_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/leases/{leaseId}/versions")
    public ResponseEntity<ApiEnvelope<LeaseVersionResult>> renew(
            @AuthUserId Long userId,
            @PathVariable @Positive Long leaseId,
            @Valid @RequestBody LeaseVersionCreateRequest request) {
        return ResponseEntity.status(201).body(ApiEnvelope.ok(leaseService.renew(userId, leaseId, request)));
    }
}
