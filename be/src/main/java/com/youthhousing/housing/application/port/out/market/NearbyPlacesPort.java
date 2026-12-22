package com.youthhousing.housing.application.port.out.market;

import java.math.BigDecimal;
import com.youthhousing.housing.application.result.market.NearbyPlaces;

public interface NearbyPlacesPort {
    NearbyPlaces nearby(BigDecimal latitude, BigDecimal longitude, String category, int radius);
}
