package com.youthhousing.housing.adapter.in.web.homecard;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.housing.adapter.in.web.ContractExamples;
import com.youthhousing.housing.adapter.in.web.dto.response.PageResponse;
import com.youthhousing.housing.adapter.in.web.expense.dto.request.ExpenseRequest;
import com.youthhousing.housing.adapter.in.web.homecard.dto.request.CreateHomeCardRequest;
import com.youthhousing.housing.adapter.in.web.homecard.dto.request.HousingAnalysisRequest;
import com.youthhousing.housing.adapter.in.web.homecard.dto.request.UpdateHomeCardRequest;
import com.youthhousing.housing.adapter.in.web.homecard.dto.response.ExpenseAnalysisResponse;
import com.youthhousing.housing.adapter.in.web.homecard.dto.response.HomeCardDetailResponse;
import com.youthhousing.housing.adapter.in.web.homecard.dto.response.HomeCardUpdateResponse;
import com.youthhousing.housing.adapter.in.web.homecard.dto.response.HomeComparisonResponse;
import com.youthhousing.housing.adapter.in.web.homecard.dto.response.HousingAnalysisResponse;
import com.youthhousing.housing.application.port.in.homecard.HomeCardUseCase;
import com.youthhousing.housing.application.result.expense.ExpenseSnapshot;
import com.youthhousing.housing.application.result.homecard.HomeItem;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 설계용 라우트. api-contract 프로필에서만 등록되며 미구현 기능은 503을 반환합니다. */
@Profile("api-contract")
@RestController
@RequestMapping(value = "/api", produces = "application/json")
@Tag(name = "F12-HomeCard", description = "설계 계약 · 서비스 연결 전. Try it out은 SERVICE_UNAVAILABLE(503).")
@ApiResponse(
        responseCode = "400",
        description = "기본 입력 검증 · INVALID_REQUEST (업무별 오류는 구현 단계)",
        content =
                @Content(
                        schema = @Schema(implementation = ErrorEnvelope.class),
                        examples =
                                @ExampleObject(
                                        name = "error",
                                        value = ContractExamples.INVALID_REQUEST)))
@ApiResponse(
        responseCode = "503",
        description = "설계 스텁 · SERVICE_UNAVAILABLE",
        content =
                @Content(
                        schema = @Schema(implementation = ErrorEnvelope.class),
                        examples =
                                @ExampleObject(
                                        name = "error",
                                        value = ContractExamples.UNAVAILABLE)))
public class HomeCardContractController {
    private final HomeCardUseCase useCase;

    public HomeCardContractController(HomeCardUseCase useCase) {
        this.useCase = useCase;
    }

    @Operation(
            operationId = "contract_listHomes",
            summary = "저장한 집 목록 · 홈/프로필",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @GetMapping("/home-cards")
    public ApiEnvelope<PageResponse<HomeItem>> listHomes(
            @AuthUserId Long userId,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(PageResponse.from(useCase.listHomes(userId, page, size)));
    }

    @Operation(
            operationId = "contract_createHome",
            summary = "관심 주택 등록 · S-02A",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
    @ApiResponse(responseCode = "201", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = ContractExamples.AUTH_REQUIRED)))
    @PostMapping("/home-cards")
    public ApiEnvelope<HomeCardDetailResponse> createHome(
            @AuthUserId Long userId,
            @RequestHeader(name = "Idempotency-Key", required = false) @Size(min = 1, max = 128)
                    String idempotencyKey,
            @Valid @RequestBody CreateHomeCardRequest request) {
        return ApiEnvelope.ok(
                HomeCardDetailResponse.from(
                        useCase.createHome(userId, idempotencyKey, request.toCommand())));
    }

    @Operation(
            operationId = "contract_getHome",
            summary = "관심 주택 상세 · S-03",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @GetMapping("/home-cards/{homeCardId}")
    public ApiEnvelope<HomeCardDetailResponse> getHome(
            @AuthUserId Long userId, @PathVariable("homeCardId") @Positive Long homeCardId) {
        return ApiEnvelope.ok(HomeCardDetailResponse.from(useCase.getHome(userId, homeCardId)));
    }

    @Operation(
            operationId = "contract_updateHome",
            summary = "집 카드 조건 수정",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @PatchMapping("/home-cards/{homeCardId}")
    public ApiEnvelope<HomeCardUpdateResponse> updateHome(
            @AuthUserId Long userId,
            @PathVariable("homeCardId") @Positive Long homeCardId,
            @Valid @RequestBody UpdateHomeCardRequest request) {
        return ApiEnvelope.ok(
                HomeCardUpdateResponse.from(
                        useCase.updateHome(userId, homeCardId, request.toCommand())));
    }

    @Operation(
            operationId = "contract_deleteHome",
            summary = "집 카드 삭제 · 계약은 유지",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
    @ApiResponse(responseCode = "204", description = "구현 후 성공 계약", content = @Content)
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = ContractExamples.AUTH_REQUIRED)))
    @DeleteMapping("/home-cards/{homeCardId}")
    public ApiEnvelope<Void> deleteHome(
            @AuthUserId Long userId, @PathVariable("homeCardId") @Positive Long homeCardId) {
        return ApiEnvelope.ok(useCase.deleteHome(userId, homeCardId));
    }

    @Operation(
            operationId = "contract_compareHome",
            summary = "동일 조건 거래 비교 · S-03/S-03C",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @GetMapping("/home-cards/{homeCardId}/comparison")
    public ApiEnvelope<HomeComparisonResponse> compareHome(
            @AuthUserId Long userId,
            @PathVariable("homeCardId") @Positive Long homeCardId,
            @RequestParam(name = "months", defaultValue = "12") @Min(1) @Max(24) int months,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(50) int limit) {
        return ApiEnvelope.ok(
                HomeComparisonResponse.from(
                        useCase.compareHome(userId, homeCardId, months, limit)));
    }

    @Operation(
            operationId = "contract_expenseHistory",
            summary = "계산 이력·과거 조건",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @GetMapping("/home-cards/{homeCardId}/expenses")
    public ApiEnvelope<PageResponse<ExpenseSnapshot>> expenseHistory(
            @AuthUserId Long userId,
            @PathVariable("homeCardId") @Positive Long homeCardId,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(
                PageResponse.from(useCase.expenseHistory(userId, homeCardId, page, size)));
    }

    @Operation(
            operationId = "contract_saveExpense",
            summary = "계산 결과 명시적 저장",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
    @ApiResponse(responseCode = "201", description = "구현 후 성공 계약")
    @ApiResponse(
            responseCode = "401",
            description = "AUTH_REQUIRED",
            content =
                    @Content(
                            schema = @Schema(implementation = ErrorEnvelope.class),
                            examples =
                                    @ExampleObject(
                                            name = "error",
                                            value = ContractExamples.AUTH_REQUIRED)))
    @PostMapping("/home-cards/{homeCardId}/expenses")
    public ApiEnvelope<ExpenseAnalysisResponse> saveExpense(
            @AuthUserId Long userId,
            @PathVariable("homeCardId") @Positive Long homeCardId,
            @RequestHeader(name = "Idempotency-Key", required = true) @Size(min = 1, max = 128)
                    String idempotencyKey,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            content =
                                    @Content(
                                            examples =
                                                    @ExampleObject(
                                                            name = "request",
                                                            value = ContractExamples.EXPENSE)))
                    @Valid
                    @RequestBody
                    ExpenseRequest request) {
        return ApiEnvelope.ok(
                ExpenseAnalysisResponse.from(
                        useCase.saveExpense(
                                userId, homeCardId, idempotencyKey, request.toCommand())));
    }

    @Operation(
            operationId = "contract_housingAnalysis",
            summary = "선택형 주거비 AI 근거 안내 · S-09",
            description =
                    "설계 단계. HOME_CARD_NOT_FOUND(소유권 격리), HOME_CARD_VALIDATION,"
                        + " EXPENSE_INPUT_INVALID, INVALID_PAGING, IDEMPOTENCY_CONFLICT,"
                        + " AI_UNAVAILABLE. 조건 변경 시 계산 이력 stale 처리. 지원금 자동 차감 없음.")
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
                                            value = ContractExamples.AUTH_REQUIRED)))
    @PostMapping("/home-cards/{homeCardId}/ai-analysis")
    public ApiEnvelope<HousingAnalysisResponse> housingAnalysis(
            @AuthUserId Long userId,
            @PathVariable("homeCardId") @Positive Long homeCardId,
            @RequestHeader(name = "Idempotency-Key", required = true) @Size(min = 1, max = 128)
                    String idempotencyKey,
            @Valid @RequestBody HousingAnalysisRequest request) {
        return ApiEnvelope.ok(
                HousingAnalysisResponse.from(
                        useCase.housingAnalysis(
                                userId, homeCardId, idempotencyKey, request.toCommand())));
    }
}
