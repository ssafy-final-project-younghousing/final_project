package com.youthhousing.housingcontract.api;

import com.youthhousing.housingcontract.api.HousingContractModels.ExpenseInput;
import com.youthhousing.housingcontract.api.HousingContractModels.ExpenseSnapshot;
import com.youthhousing.housingcontract.api.HousingContractModels.PropertyType;
import com.youthhousing.housingcontract.api.HousingContractModels.RateResult;
import com.youthhousing.housingcontract.api.HousingContractModels.SimulationInput;
import com.youthhousing.housingcontract.api.HousingContractModels.SimulationResult;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;

/** 설계용 라우트. api-contract 프로필에서만 등록되며 미구현 기능은 503을 반환합니다. */
@Profile("api-contract")
@RestController
@RequestMapping(value = "/api", produces = "application/json")
@Tag(name = "F12-Expense", description = "설계 계약 · 서비스 연결 전. Try it out은 SERVICE_UNAVAILABLE(503).")
@ApiResponse(responseCode = "400", description = "기본 입력 검증 · INVALID_REQUEST (업무별 오류는 구현 단계)", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
@ApiResponse(responseCode = "503", description = "설계 스텁 · SERVICE_UNAVAILABLE", content = @Content(schema = @Schema(implementation = ErrorEnvelope.class)))
public class ExpenseContractController {

    @Operation(operationId = "contract_previewExpense", summary = "월 부담 미리보기 · S-04", description = "설계 단계. EXPENSE_INPUT_INVALID. 금액 입력은 만원 정수, 원 단위 HALF_UP와 만원 표시를 함께 반환. 미저장.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @PostMapping("/expenses/preview")
    public ApiEnvelope<ExpenseSnapshot> previewExpense(
            @Valid @RequestBody ExpenseInput request
    ) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    @Operation(operationId = "contract_simulateExpense", summary = "월 부담 변경 비교 · S-04S", description = "설계 단계. SIMULATION_INPUT_INVALID, EXPENSE_INPUT_INVALID, SIMULATION_RATE_LIMITED. baseline 1건+시나리오 1~5건, 고유 scenarioKey. 동일 계산식 사용, 저장하지 않습니다.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @PostMapping("/expenses/simulations")
    public ApiEnvelope<SimulationResult> simulateExpense(
            @Valid @RequestBody SimulationInput request
    ) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    @Operation(operationId = "contract_jeonseLoanRates", summary = "HF 참고 금리 · S-04R", description = "설계 단계. REFERENCE_FILTER_INVALID. AVAILABLE/NO_DATA/STALE/UNAVAILABLE. 은행 A 등 Figma 수치는 시연값. 서로 다른 집계 평균 단순 합산 금지.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/reference/jeonse-loan-rates")
    public ApiEnvelope<RateResult> jeonseLoanRates(
            @RequestParam(name = "loanYm", defaultValue = "L3M") String loanYm,
            @RequestParam(name = "propertyType", required = false) PropertyType propertyType,
            @RequestParam(name = "houseSubType", required = false) String houseSubType,
            @RequestParam(name = "ageBand", required = false) String ageBand,
            @RequestParam(name = "jobCode", required = false) String jobCode
    ) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }
}
