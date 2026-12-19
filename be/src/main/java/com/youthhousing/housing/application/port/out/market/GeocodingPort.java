package com.youthhousing.housing.application.port.out.market;

import com.youthhousing.housing.application.result.market.AddressCoordinates;

public interface GeocodingPort {
    AddressCoordinates coordinates(String address);
}
