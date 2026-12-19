package com.youthhousing.housing.adapter.in.web.market;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.housing.application.port.in.market.GeocodingUseCase;
import com.youthhousing.housing.application.result.market.AddressCoordinates;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.constraints.Size;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!api-contract")
public class CoordinatesController {
    private final GeocodingUseCase geocoding;

    public CoordinatesController(GeocodingUseCase geocoding) {
        this.geocoding = geocoding;
    }

    @Operation(summary = "선택한 주소의 실제 지도 좌표 조회")
    @GetMapping("/api/addresses/coordinates")
    public ApiEnvelope<AddressCoordinates> coordinates(
        @RequestParam("query") @Size(min = 1, max = 100) String query) {
        return ApiEnvelope.ok(geocoding.coordinates(query));
    }
}
