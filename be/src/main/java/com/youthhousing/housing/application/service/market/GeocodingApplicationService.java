package com.youthhousing.housing.application.service.market;

import com.youthhousing.housing.application.port.in.market.GeocodingUseCase;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.result.market.AddressCoordinates;

public final class GeocodingApplicationService implements GeocodingUseCase {
    private final GeocodingPort port;

    public GeocodingApplicationService(GeocodingPort port) {
        this.port = port;
    }

    public AddressCoordinates coordinates(String address) {
        return port.coordinates(address);
    }
}
