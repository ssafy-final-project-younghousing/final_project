package com.youthhousing.consultation.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.api.ItemsResponse;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.error.ValidationErrorCode;
import com.youthhousing.consultation.api.dto.ConsultationAnswerRequest;
import com.youthhousing.consultation.api.dto.ConsultationStartRequest;
import com.youthhousing.consultation.api.dto.ConsultationSummary;
import com.youthhousing.consultation.api.dto.ConsultationView;
import com.youthhousing.consultation.application.ConsultationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Feature 4 · 보증금 상담 API (화면 B-03, B-08~B-10). 설계 원본은 static/openapi/feat3-feat4.yaml의 Consultations 태그. */
@Tag(name = "Consultations", description = """
        **Feature 4 · 보증금 반환 상담.** 질문은 동기(서버 규칙으로 빠진 사실을 하나씩), 분석은 비동기(ANALYZING 동안 GET 폴링)입니다.
        상태: NEEDS_INFO → ANALYZING → COMPLETED / FAILED, COMPLETED·FAILED → ANALYZING(재분석).""")
@ValidationErrorCode(ErrorCode.CONSULTATION_VALIDATION)
@RestController
@RequestMapping("/api")
public class ConsultationController {

    private final ConsultationService consultationService;

    public ConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    @Operation(operationId = "listConsultationsByLease", summary = "계약별 상담 목록",
            description = "계약의 상담을 최신순으로 돌려줍니다. B-03에서 지난 상담을 다시 열 때 씁니다. judgement는 최신 분석의 판단(분석 전이면 null)입니다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND (타인 소유·삭제됨·없음)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/leases/{leaseId}/consultations")
    public ApiEnvelope<ItemsResponse<ConsultationSummary>> list(
            @AuthUserId Long userId,
            @Parameter(description = "계약 ID (lease.lease_id)") @PathVariable @Positive Long leaseId) {
        List<ConsultationSummary> items = consultationService.list(userId, leaseId);
        return ApiEnvelope.ok(new ItemsResponse<>(items));
    }

    @Operation(operationId = "startConsultation", summary = "상담 시작 (B-08)", description = """
            상담 사건을 만들고 사용자가 보완한 사실을 저장합니다. 계약·반환·입주 체크 값은 서버가 자동으로 채웁니다.
            - 빠진 필수 사실이 있으면 status=NEEDS_INFO와 첫 질문(question)을 돌려줍니다.
            - 빠진 것이 없으면 status=ANALYZING으로 분석을 시작합니다. 결과는 GET /api/consultations/{caseId}로 받습니다.
            - seniorRights·depositInsurance에 UNKNOWN을 보내면 "모름"으로 기록하고 다시 묻지 않습니다.""")
    @ApiResponse(responseCode = "201", description = "상담 생성. Location 헤더 = /api/consultations/{caseId}")
    @ApiResponse(responseCode = "400", description = "CONSULTATION_VALIDATION (moveOutDate 없음, 선택지 밖의 값)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "LEASE_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "429", description = "AI_RATE_LIMITED (바로 분석을 시작하는 경우, 사용자당 분당 10회)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/leases/{leaseId}/consultations")
    public ResponseEntity<ApiEnvelope<ConsultationView>> start(
            @AuthUserId Long userId,
            @Parameter(description = "계약 ID (lease.lease_id)") @PathVariable @Positive Long leaseId,
            @Valid @RequestBody ConsultationStartRequest request) {
        ConsultationView view = consultationService.start(userId, leaseId, request);
        return ResponseEntity.created(URI.create("/api/consultations/" + view.caseId())).body(ApiEnvelope.ok(view));
    }

    @Operation(operationId = "getConsultation", summary = "상담 조회 · 결과 (B-10)", description = """
            상담의 현재 상태를 돌려줍니다. ANALYZING 동안 fe는 2초 간격으로 다시 호출합니다.
            - COMPLETED: analysis에 최신 분석 결과와 인용이 있습니다 (이전 분석은 저장되어 있지만 최신 것만 담습니다).
            - FAILED: failure에 사유가 있습니다. POST /api/consultations/{caseId}/analyses로 다시 시도합니다.
            - facts의 계약 값은 조회 시점 기준입니다. 분석 당시 값은 analysis.result.remaining에 남습니다.
            계약이 삭제되면 상담도 404 CONSULTATION_NOT_FOUND입니다.""")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "CONSULTATION_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @GetMapping("/consultations/{caseId}")
    public ApiEnvelope<ConsultationView> get(
            @AuthUserId Long userId,
            @Parameter(description = "상담 ID (consultation_case.case_id)") @PathVariable @Positive Long caseId) {
        return ApiEnvelope.ok(consultationService.get(userId, caseId));
    }

    @Operation(operationId = "answerConsultationQuestion", summary = "추가 질문 답변 (B-09)", description = """
            지금 질문(question.questionId)에 답합니다. 답은 상담 사실에 반영되고 revision이 1 증가합니다.
            - unknown=true면 "모름"으로 기록하고, 결과에서 그 조건은 "추가 확인 필요"로 남습니다.
            - 남은 질문이 있으면 다음 질문을, 없으면 status=ANALYZING으로 분석을 시작합니다.
            - 지금 묻고 있지 않은 질문에 답하거나 NEEDS_INFO가 아니면 409 CONSULTATION_STATE_CONFLICT.""")
    @ApiResponse(responseCode = "200", description = "반영 성공 (다음 질문 또는 분석 시작)")
    @ApiResponse(responseCode = "400", description = "CONSULTATION_VALIDATION (날짜 형식, 미래 날짜, 선택지 밖의 값, 모름 불가 질문)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "CONSULTATION_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "CONSULTATION_STATE_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "429", description = "AI_RATE_LIMITED (마지막 답변으로 분석을 시작하는 경우)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/consultations/{caseId}/answers")
    public ApiEnvelope<ConsultationView> answer(
            @AuthUserId Long userId,
            @Parameter(description = "상담 ID (consultation_case.case_id)") @PathVariable @Positive Long caseId,
            @Valid @RequestBody ConsultationAnswerRequest request) {
        return ApiEnvelope.ok(consultationService.answer(userId, caseId, request));
    }

    @Operation(operationId = "reanalyzeConsultation", summary = "상담 재분석", description = """
            최신 계약·반환 값과 현재 사실로 분석을 다시 돌립니다. 이전 분석 결과는 지우지 않습니다.
            COMPLETED·FAILED일 때 가능하며, 질문이 더 남지 않은 NEEDS_INFO(상담 중 입주 체크가 채워진 경우)도 분석을 시작합니다.
            그 밖의 상태면 409 CONSULTATION_STATE_CONFLICT.""")
    @ApiResponse(responseCode = "202", description = "분석 접수 (status=ANALYZING). 결과는 GET /api/consultations/{caseId}로 받습니다.")
    @ApiResponse(responseCode = "401", description = "AUTH_REQUIRED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "404", description = "CONSULTATION_NOT_FOUND", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "409", description = "CONSULTATION_STATE_CONFLICT", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @ApiResponse(responseCode = "429", description = "AI_RATE_LIMITED", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
    @PostMapping("/consultations/{caseId}/analyses")
    public ResponseEntity<ApiEnvelope<ConsultationView>> reanalyze(
            @AuthUserId Long userId,
            @Parameter(description = "상담 ID (consultation_case.case_id)") @PathVariable @Positive Long caseId) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiEnvelope.ok(consultationService.reanalyze(userId, caseId)));
    }
}
