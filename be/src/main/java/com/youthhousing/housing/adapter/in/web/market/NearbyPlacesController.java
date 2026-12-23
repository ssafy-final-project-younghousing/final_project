package com.youthhousing.housing.adapter.in.web.market;

import java.math.BigDecimal;
import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.housing.application.port.in.market.NearbyPlacesUseCase;
import com.youthhousing.housing.application.result.market.NearbyPlaces;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!api-contract")
public class NearbyPlacesController {
    private final NearbyPlacesUseCase places;

    public NearbyPlacesController(NearbyPlacesUseCase places) {
        this.places = places;
    }

    @Operation(summary = "선택 위치 주변 아파트·생활 시설 조회", description = "APT는 카카오 Local 단지 우선, 장애 또는 결과 없음 시 OpenStreetMap·Photon/Overpass로 보완, OFFICETEL은 카카오 Local 오피스텔. 주택 trades는 당월 같은 지번·유형의 전월세·전용면적별 최근 신고 각 1건(만원), null은 조회 불가. 기타 카테고리는 OpenStreetMap 또는 카카오 Local · 거리순 주택 최대 30건, 기타 최대 15건. 거리 단위는 m이며 보행 거리가 아닌 직선 거리입니다.")
    @GetMapping("/api/places/nearby")
    public ApiEnvelope<NearbyPlaces> nearby(
        @RequestParam @DecimalMin("33") @DecimalMax("39") BigDecimal latitude,
        @RequestParam @DecimalMin("124") @DecimalMax("132") BigDecimal longitude,
        @RequestParam(defaultValue = "SW8") @Pattern(regexp = "APT|OFFICETEL|SW8|CS2|MT1|HP8|PM9|PK6") String category,
        @RequestParam(defaultValue = "1000") @Min(100) @Max(2000) int radius) {
        return ApiEnvelope.ok(places.nearby(latitude, longitude, category, radius));
    }
}
