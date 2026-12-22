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

    @Operation(summary = "선택 위치 주변 아파트·생활 시설 조회", description = "APT는 OpenStreetMap·Photon/Overpass의 아파트 단지이며 장애 시 카카오 Local로 보완, 나머지 카테고리는 OpenStreetMap 또는 카카오 Local · 거리순 최대 15건. 거리 단위는 m이며 보행 거리가 아닌 직선 거리입니다.")
    @GetMapping("/api/places/nearby")
    public ApiEnvelope<NearbyPlaces> nearby(
        @RequestParam @DecimalMin("33") @DecimalMax("39") BigDecimal latitude,
        @RequestParam @DecimalMin("124") @DecimalMax("132") BigDecimal longitude,
        @RequestParam(defaultValue = "SW8") @Pattern(regexp = "APT|SW8|CS2|MT1|HP8|PM9|PK6") String category,
        @RequestParam(defaultValue = "1000") @Min(100) @Max(2000) int radius) {
        return ApiEnvelope.ok(places.nearby(latitude, longitude, category, radius));
    }
}
