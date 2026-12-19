package com.youthhousing.housing.application.port.in.market;

import com.youthhousing.housing.application.result.market.AddressCoordinates;

public interface GeocodingUseCase {
    AddressCoordinates coordinates(String address);
}
