package com.youthhousing.housing.adapter.in.web.market;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.api.ErrorEnvelope;
import com.youthhousing.housing.adapter.in.web.ContractExamples;
import com.youthhousing.housing.adapter.in.web.market.dto.response.AddressSearchResponse;
import com.youthhousing.housing.adapter.in.web.market.dto.response.BuildingResponse;
import com.youthhousing.housing.adapter.in.web.market.dto.response.DongClustersResponse;
import com.youthhousing.housing.adapter.in.web.market.dto.response.TransactionsResponse;
import com.youthhousing.housing.application.port.in.market.MarketUseCase;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** 설계용 라우트. api-contract 프로필에서만 등록되며 미구현 기능은 503을 반환합니다. */
@Profile("api-contract")
@RestController
@RequestMapping(value = "/api", produces = "application/json")
@Tag(name = "F12-Market", description = "설계 계약 · 서비스 연결 전. Try it out은 SERVICE_UNAVAILABLE(503).")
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
public class MarketContractController {
    private final MarketUseCase useCase;

    public MarketContractController(MarketUseCase useCase) {
        this.useCase = useCase;
    }

    @Operation(
            operationId = "contract_dongClusters",
            summary = "동별 실거래 클러스터 · S-02",
            description =
                    "설계 단계. INVALID_BOUNDS, INVALID_QUERY_PARAM. months=3/6/12/24. ALL 임차유형은 합친"
                        + " 중앙값을 만들지 않습니다.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/map/dong-clusters")
    public ApiEnvelope<DongClustersResponse> dongClusters(
            @RequestParam(name = "swLat", required = true) BigDecimal swLat,
            @RequestParam(name = "swLng", required = true) BigDecimal swLng,
            @RequestParam(name = "neLat", required = true) BigDecimal neLat,
            @RequestParam(name = "neLng", required = true) BigDecimal neLng,
            @RequestParam(name = "propertyType", defaultValue = "ALL") PropertyType propertyType,
            @RequestParam(name = "leaseType", defaultValue = "MONTHLY_RENT") LeaseType leaseType,
            @RequestParam(name = "areaBucket", defaultValue = "ALL") String areaBucket,
            @RequestParam(name = "months", defaultValue = "12") @Min(1) @Max(24) int months) {
        return ApiEnvelope.ok(
                DongClustersResponse.from(
                        useCase.dongClusters(
                                swLat,
                                swLng,
                                neLat,
                                neLng,
                                propertyType,
                                leaseType,
                                areaBucket,
                                months)));
    }

    @Operation(
            operationId = "contract_dongTransactions",
            summary = "동별 실거래 목록·더 보기 · S-02B/S-03B",
            description =
                    "설계 단계. INVALID_BJD_CODE, LEGAL_DONG_NOT_FOUND, INVALID_PAGING. months=1..24,"
                        + " size<=50. dealDate DESC,id DESC. RI는 UMD로 롤업.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/map/dongs/{bjdCode}/transactions")
    public ApiEnvelope<TransactionsResponse> dongTransactions(
            @PathVariable("bjdCode") @Pattern(regexp = "[0-9]{10}") String bjdCode,
            @RequestParam(name = "propertyType", defaultValue = "ALL") PropertyType propertyType,
            @RequestParam(name = "leaseType", defaultValue = "MONTHLY_RENT") LeaseType leaseType,
            @RequestParam(name = "months", defaultValue = "12") @Min(1) @Max(24) int months,
            @RequestParam(name = "areaM2", required = false) BigDecimal areaM2,
            @RequestParam(name = "areaTolerancePct", defaultValue = "10")
                    BigDecimal areaTolerancePct,
            @RequestParam(name = "areaBucket", defaultValue = "ALL") String areaBucket,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(
                TransactionsResponse.from(
                        useCase.dongTransactions(
                                bjdCode,
                                propertyType,
                                leaseType,
                                months,
                                areaM2,
                                areaTolerancePct,
                                areaBucket,
                                page,
                                size)));
    }

    @Operation(
            operationId = "contract_addressSearch",
            summary = "주소 검색 · 등록 드로어",
            description =
                    "설계 단계. ADDRESS_QUERY_INVALID, ADDRESS_RATE_LIMITED, ADDRESS_PROVIDER_ERROR,"
                        + " ADDRESS_TIMEOUT. 좌표 비반환. POI·정확한 핀은 별도 공급 계약이 필요합니다.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/addresses/search")
    public ApiEnvelope<AddressSearchResponse> addressSearch(
            @RequestParam(name = "query") @Size(min = 1, max = 100) String query,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(30) int size) {
        return ApiEnvelope.ok(AddressSearchResponse.from(useCase.addressSearch(query, size)));
    }

    @Operation(
            operationId = "contract_buildingLookup",
            summary = "건축물대장 요약 · S-03B",
            description =
                    "설계 단계. INVALID_PARCEL_KEY, BUILDING_NOT_FOUND, BUILDING_PROVIDER_UNAVAILABLE."
                        + " 다중 표제부 선택·30일 캐시. 위반 여부를 추론하지 않습니다.")
    @ApiResponse(responseCode = "200", description = "구현 후 성공 계약")
    @SecurityRequirements
    @GetMapping("/buildings/lookup")
    public ApiEnvelope<BuildingResponse> buildingLookup(
            @RequestParam(name = "sggCode", required = true) String sggCode,
            @RequestParam(name = "bjdongCode", required = true) String bjdongCode,
            @RequestParam(name = "platGbCd", defaultValue = "0") String platGbCd,
            @RequestParam(name = "bun", required = true) String bun,
            @RequestParam(name = "ji", defaultValue = "0000") String ji) {
        return ApiEnvelope.ok(
                BuildingResponse.from(
                        useCase.buildingLookup(sggCode, bjdongCode, platGbCd, bun, ji)));
    }
}
