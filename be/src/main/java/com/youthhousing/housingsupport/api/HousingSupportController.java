package com.youthhousing.housingsupport.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.housingsupport.api.dto.request.ComparePolicyConditionsRequest;
import com.youthhousing.housingsupport.api.dto.request.HousingProfileRequest;
import com.youthhousing.housingsupport.api.dto.request.NoticeQuestionRequest;
import com.youthhousing.housingsupport.api.dto.request.PolicyQuestionRequest;
import com.youthhousing.housingsupport.api.dto.response.HousingProfileResponse;
import com.youthhousing.housingsupport.api.dto.response.MedianIncomeResponse;
import com.youthhousing.housingsupport.api.dto.response.NoticeAnswerResponse;
import com.youthhousing.housingsupport.api.dto.response.NoticeDetailResponse;
import com.youthhousing.housingsupport.api.dto.response.NoticeItem;
import com.youthhousing.housingsupport.api.dto.response.PageResponse;
import com.youthhousing.housingsupport.api.dto.response.PolicyAnswerResponse;
import com.youthhousing.housingsupport.api.dto.response.PolicyComparisonResponse;
import com.youthhousing.housingsupport.api.dto.response.PolicyDetailResponse;
import com.youthhousing.housingsupport.api.dto.response.PolicyItem;
import com.youthhousing.housingsupport.api.dto.response.PolicyRecommendationsResponse;
import com.youthhousing.housingsupport.application.HousingSupportService;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 설계용 라우트. api-contract 프로필에서만 등록되며 미구현 기능은 503을 반환합니다. */
@Profile("api-contract")
@RestController
@RequestMapping(value = "/api", produces = "application/json")
@Tag(
        name = "F12-HousingSupport",
        description = "설계 계약 · 서비스 연결 전. Try it out은 SERVICE_UNAVAILABLE(503).")
@ApiResponse(
        responseCode = "400",
        description = "기본 입력 검증 · INVALID_REQUEST (업무별 오류는 구현 단계)",
        content =
                @Content(
                        schema = @Schema(implementation = ErrorEnvelope.class),
                        examples =
                                @ExampleObject(
                                        name = "error",
                                        value = HousingSupportApiExamples.INVALID_REQUEST)))
@ApiResponse(
        responseCode = "503",
        description = "설계 스텁 · SERVICE_UNAVAILABLE",
        content =
                @Content(
                        schema = @Schema(implementation = ErrorEnvelope.class),
                        examples =
                                @ExampleObject(
                                        name = "error",
                                        value = HousingSupportApiExamples.UNAVAILABLE)))
public class HousingSupportController {
    private final HousingSupportService service;

    public HousingSupportController(HousingSupportService service) {
        this.service = service;
    }

    @Operation(
            operationId = "contract_getHousingProfile",
            summary = "내 지원 조건 조회 · S-05/프로필",
            description = "설계 단계. ")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = HousingSupportApiExamples.AUTH_REQUIRED)))
    @GetMapping("/housing-profile")
    public ApiEnvelope<HousingProfileResponse> getHousingProfile(@AuthUserId Long userId) {
        return ApiEnvelope.ok(service.getHousingProfile(userId));
    }

    @Operation(
            operationId = "contract_saveHousingProfile",
            summary = "지원 조건 전체 저장·선택 해제",
            description =
                    "설계 단계. PROFILE_VALUE_INVALID. 최대 관심지역 5곳, 생략/null 조건 해제, false/null 구분. 정확 소득"
                        + " 미수집.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = HousingSupportApiExamples.AUTH_REQUIRED)))
    @PutMapping("/housing-profile")
    public ApiEnvelope<HousingProfileResponse> saveHousingProfile(
            @AuthUserId Long userId, @Valid @RequestBody HousingProfileRequest request) {
        return ApiEnvelope.ok(service.saveHousingProfile(userId, request));
    }

    @Operation(
            operationId = "contract_medianIncome",
            summary = "가구원수별 기준 중위소득표",
            description = "설계 단계. INVALID_YEAR. 생략 시 최신 적재 연도. 원 단위, householdSize 오름차순.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/reference/median-income")
    public ApiEnvelope<MedianIncomeResponse> medianIncome(
            @RequestParam(name = "year", required = false) Integer year) {
        return ApiEnvelope.ok(service.medianIncome(year));
    }

    @Operation(
            operationId = "contract_recommendPolicies",
            summary = "조건 기반 추천 · S-06",
            description =
                    "설계 단계. PROFILE_VALUE_INVALID, INVALID_PAGING, POLICY_DATA_UNAVAILABLE. 선택 인증."
                        + " preferredRegions와 전국 정책 평가. 자유 텍스트·미입력은 REVIEW_REQUIRED.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/policies/recommendations")
    public ApiEnvelope<PolicyRecommendationsResponse> recommendPolicies(
            @RequestParam(name = "ageBand", required = false) AgeBand ageBand,
            @RequestParam(name = "regionSido", required = false) String regionSido,
            @RequestParam(name = "regionSigungu", required = false) String regionSigungu,
            @RequestParam(name = "householdType", required = false) HouseholdType householdType,
            @RequestParam(name = "householdSize", required = false) Integer householdSize,
            @RequestParam(name = "incomeBand", required = false) IncomeBand incomeBand,
            @RequestParam(name = "isHomeless", required = false) Boolean isHomeless,
            @RequestParam(name = "source", required = false) String source,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(
                service.recommendPolicies(
                        ageBand,
                        regionSido,
                        regionSigungu,
                        householdType,
                        householdSize,
                        incomeBand,
                        isHomeless,
                        source,
                        page,
                        size));
    }

    @Operation(
            operationId = "contract_searchPolicies",
            summary = "정책 검색·전체 지원",
            description =
                    "설계 단계. INVALID_QUERY_PARAM, INVALID_PAGING, POLICY_DATA_UNAVAILABLE. q 정제 후 2자"
                        + " 이상, relevance DESC.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/policies/search")
    public ApiEnvelope<PageResponse<PolicyItem>> searchPolicies(
            @RequestParam(name = "q", required = false) @Size(min = 2, max = 200) String q,
            @RequestParam(name = "regionSido", required = false) String regionSido,
            @RequestParam(name = "regionSigungu", required = false) String regionSigungu,
            @RequestParam(name = "source", required = false) String source,
            @RequestParam(name = "lifeTag", required = false) String lifeTag,
            @RequestParam(name = "themeTag", required = false) String themeTag,
            @RequestParam(name = "onlineOnly", required = false) Boolean onlineOnly,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(
                service.searchPolicies(
                        q,
                        regionSido,
                        regionSigungu,
                        source,
                        lifeTag,
                        themeTag,
                        onlineOnly,
                        page,
                        size));
    }

    @Operation(
            operationId = "contract_getPolicy",
            summary = "정책 상세·원문·서식 · S-07",
            description =
                    "설계 단계. POLICY_NOT_FOUND, POLICY_VERSION_NOT_FOUND,"
                        + " POLICY_VERSION_UNAVAILABLE(410). 버전 고정, 원문 URL·서식·기관 연락처 제공.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/policies/{policyId}")
    public ApiEnvelope<PolicyDetailResponse> getPolicy(
            @PathVariable("policyId") @Positive Long policyId,
            @RequestParam(name = "policyVersionId", required = false) Long policyVersionId) {
        return ApiEnvelope.ok(service.getPolicy(policyId, policyVersionId));
    }

    @Operation(
            operationId = "contract_policyQuestion",
            summary = "정책 원문 기반 Q&A",
            description =
                    "설계 단계. AI_QUESTION_INVALID, IDEMPOTENCY_CONFLICT, AI_RATE_LIMITED,"
                        + " AI_UNAVAILABLE. 선택 버전 원문 인용 필수.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = HousingSupportApiExamples.AUTH_REQUIRED)))
    @PostMapping("/policies/{policyId}/ai-qa")
    public ApiEnvelope<PolicyAnswerResponse> policyQuestion(
            @AuthUserId Long userId,
            @PathVariable("policyId") @Positive Long policyId,
            @RequestHeader(name = "Idempotency-Key", required = true) @Size(min = 1, max = 128)
                    String idempotencyKey,
            @Valid @RequestBody PolicyQuestionRequest request) {
        return ApiEnvelope.ok(service.policyQuestion(userId, policyId, idempotencyKey, request));
    }

    @Operation(
            operationId = "contract_listNotices",
            summary = "주택 모집공고 목록",
            description =
                    "설계 단계. INVALID_QUERY_PARAM, INVALID_PAGING. active_snapshot 기준, endYmd ASC,id"
                        + " DESC.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/notices")
    public ApiEnvelope<PageResponse<NoticeItem>> listNotices(
            @RequestParam(name = "noticeKind", required = false) String noticeKind,
            @RequestParam(name = "brtcCode", required = false) String brtcCode,
            @RequestParam(name = "signguCode", required = false) String signguCode,
            @RequestParam(name = "statusName", required = false) String statusName,
            @RequestParam(name = "q", required = false) @Size(min = 2, max = 200) String q,
            @RequestParam(name = "groupByPblanc", defaultValue = "true") boolean groupByPblanc,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(
                service.listNotices(
                        noticeKind,
                        brtcCode,
                        signguCode,
                        statusName,
                        q,
                        groupByPblanc,
                        page,
                        size));
    }

    @Operation(
            operationId = "contract_getNotice",
            summary = "모집공고 상세·임대조건 · S-08",
            description =
                    "설계 단계. NOTICE_NOT_FOUND. 임대/분양 원본 필드와 원 금액·단위 검증 여부. 첨부 평면도 제공을 보장하지 않습니다.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/notices/{noticeId}")
    public ApiEnvelope<NoticeDetailResponse> getNotice(
            @PathVariable("noticeId") @Positive Long noticeId) {
        return ApiEnvelope.ok(service.getNotice(noticeId));
    }

    @Operation(
            operationId = "contract_noticeQuestion",
            summary = "모집공고 메타데이터 Q&A",
            description =
                    "설계 단계. AI_QUESTION_INVALID, NOTICE_NOT_FOUND, IDEMPOTENCY_CONFLICT,"
                        + " AI_RATE_LIMITED, AI_UNAVAILABLE. PDF 원문 미포함 경계를 표시.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = HousingSupportApiExamples.AUTH_REQUIRED)))
    @PostMapping("/notices/{noticeId}/ai-qa")
    public ApiEnvelope<NoticeAnswerResponse> noticeQuestion(
            @AuthUserId Long userId,
            @PathVariable("noticeId") @Positive Long noticeId,
            @RequestHeader(name = "Idempotency-Key", required = true) @Size(min = 1, max = 128)
                    String idempotencyKey,
            @Valid @RequestBody NoticeQuestionRequest request) {
        return ApiEnvelope.ok(service.noticeQuestion(userId, noticeId, idempotencyKey, request));
    }

    @Operation(
            operationId = "contract_comparePolicies",
            summary = "저장하지 않는 조건 전후 비교 · S-06C/D/E",
            description =
                    "설계 단계. COMPARISON_INPUT_INVALID, COMPARISON_BASIS_CHANGED(409),"
                        + " POLICY_DATA_UNAVAILABLE. 페이지 전에 전체 집계, 동일 버전 스냅샷,"
                        + " READY/NO_CHANGE/NO_MATCH/INCOMPLETE. 프로필 저장과 분리.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @PostMapping("/policies/comparisons")
    public ApiEnvelope<PolicyComparisonResponse> comparePolicies(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            content =
                                    @Content(
                                            examples =
                                                    @ExampleObject(
                                                            name = "request",
                                                            value =
                                                                    HousingSupportApiExamples
                                                                            .POLICY_COMPARISON)))
                    @Valid
                    @RequestBody
                    ComparePolicyConditionsRequest request) {
        return ApiEnvelope.ok(service.comparePolicies(request));
    }
}
