package com.youthhousing.housing.adapter.in.web.market;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.housing.adapter.in.web.market.dto.response.HexClustersResponse;
import com.youthhousing.housing.application.port.in.market.HexClusterUseCase;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** H3 육각형 공간 클러스터 조회 및 ETag/304 조건부 응답 컨트롤러. */
@RestController
@Profile("!api-contract")
@RequestMapping(value = "/api", produces = "application/json")
@Tag(name = "F1-HexMap", description = "H3 육각형 공간 인덱싱 기반 생활권 시세 조회")
public class HexMapController {
    // Dependencies
    private final HexClusterUseCase useCase;

    // Constructor
    public HexMapController(HexClusterUseCase useCase) {
        this.useCase = useCase;
    }

    // API endpoints
    @Operation(
        operationId = "hexClusters",
        summary = "H3 육각형 생활권 시세 클러스터 조회",
        description = "resolution(7|8)과 콤마 구분 cells를 받아 차분(Delta) 집계 결과와 캐시 진단 지표를 반환합니다.")
    @ApiResponse(responseCode = "200", description = "집계 성공")
    @ApiResponse(responseCode = "304", description = "ETag 일치(본문 없음)")
    @SecurityRequirements
    @GetMapping("/map/hex-clusters")
    public ResponseEntity<ApiEnvelope<HexClustersResponse>> hexClusters(
        @RequestParam(name = "resolution", defaultValue = "8") int resolution,
        @RequestParam(name = "cells") String cells,
        @RequestParam(name = "propertyType", defaultValue = "ALL") PropertyType propertyType,
        @RequestParam(name = "leaseType", defaultValue = "MONTHLY_RENT") LeaseType leaseType,
        @RequestParam(name = "months", defaultValue = "12") @Min(1) @Max(24) int months,
        @RequestParam(name = "maxMonthlyBudgetManwon", required = false) Long maxMonthlyBudgetManwon,
        @RequestHeader(name = "If-None-Match", required = false) String ifNoneMatch) {
        List<String> hexIds = Arrays.stream(cells.split(","))
            .map(String::strip)
            .filter(s -> !s.isEmpty())
            .toList();
        HexClusterResult result = useCase.hexClusters(
            resolution,
            hexIds,
            propertyType,
            leaseType,
            months,
            maxMonthlyBudgetManwon);
        String etag = result.diagnostics().etag();
        CacheControl cacheControl = CacheControl.maxAge(Duration.ofSeconds(30)).cachePrivate();
        if (ifNoneMatch != null && etagMatches(ifNoneMatch, etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                .eTag(etag)
                .cacheControl(cacheControl)
                .build();
        }
        return ResponseEntity.ok()
            .eTag(etag)
            .cacheControl(cacheControl)
            .body(ApiEnvelope.ok(HexClustersResponse.from(result)));
    }

    // Private helpers
    private static boolean etagMatches(String header, String etag) {
        for (String candidate : header.split(",")) {
            String trimmed = candidate.strip();
            if ("*".equals(trimmed) || etag.equals(trimmed)) {
                return true;
            }
        }
        return false;
    }
}
