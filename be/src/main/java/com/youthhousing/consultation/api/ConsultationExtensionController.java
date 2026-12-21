package com.youthhousing.consultation.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.common.error.ValidationErrorCode;
import com.youthhousing.consultation.api.dto.ConsultationFactsRequest;
import com.youthhousing.consultation.api.dto.ConsultationMessageRequest;
import com.youthhousing.consultation.api.dto.ConsultationView;
import com.youthhousing.consultation.application.ConsultationService;
import com.youthhousing.consultation.application.ConsultationChatHistory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import com.youthhousing.consultation.application.ConsultationFollowupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 저장된 상담 정보 수정과 근거 기반 후속 질문. 기존 계약·반환 API 구조를 유지한다. */
@RestController
@RequestMapping("/api/consultations")
@Tag(name = "Consultations")
@ValidationErrorCode(ErrorCode.CONSULTATION_VALIDATION)
public class ConsultationExtensionController {
    // Dependencies
    private final ConsultationService consultations;
    private final ConsultationFollowupService followups;
    private final ConsultationChatHistory chats;

    // Constructor
    public ConsultationExtensionController(ConsultationService consultations, ConsultationFollowupService followups, ConsultationChatHistory chats) {
        this.consultations = consultations;
        this.followups = followups;
        this.chats = chats;
    }

    // API endpoints
    @PatchMapping("/{caseId}/facts")
    @Operation(summary = "저장한 상담 정보 수정", description = "revision 확인 후 사실을 저장하며 분석은 시작하지 않습니다. 분석 중·충돌은409.")
    public ApiEnvelope<ConsultationView> updateFacts(
        @AuthUserId Long userId,
        @PathVariable @Positive Long caseId,
        @Valid @RequestBody ConsultationFactsRequest request) {
        return ApiEnvelope.ok(consultations.updateFacts(userId, caseId, request));
    }

    @GetMapping("/{caseId}/messages")
    @Operation(summary = "현재 상담 대화 복원", description = "현재 사실 버전의 대화를 오래된 순서로 반환합니다. size는 질문·답변 쌍 수입니다.")
    public ApiEnvelope<ConsultationChatHistory.Page> messages(
        @AuthUserId Long userId,
        @PathVariable @Positive Long caseId,
        @RequestParam(required = false) @Positive Long beforeId,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(chats.page(userId, caseId, beforeId, size));
    }

    @PostMapping("/{caseId}/messages")
    @Operation(summary = "상담 대화로 이어서 질문", description = "현재 사실·검색 원문을 사용한 GMS 답변. 원문 인용 검증 실패·모델 장애는503. 대화는 계정·사례·사실 버전별로 저장합니다.")
    public ApiEnvelope<ConsultationFollowupService.Reply> message(
        @AuthUserId Long userId,
        @PathVariable @Positive Long caseId,
        @RequestHeader(value = "Idempotency-Key", required = false) @Size(min = 1, max = 80) String requestKey,
        @Valid @RequestBody ConsultationMessageRequest request) {
        return ApiEnvelope.ok(followups.reply(userId, caseId, request.question(), request.history(),
            requestKey == null ? UUID.randomUUID().toString() : requestKey));
    }
}
