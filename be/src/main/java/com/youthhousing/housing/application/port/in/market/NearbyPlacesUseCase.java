package com.youthhousing.housing.application.port.in.market;

import java.math.BigDecimal;
import com.youthhousing.housing.application.result.market.NearbyPlaces;

public interface NearbyPlacesUseCase {
    NearbyPlaces nearby(BigDecimal latitude, BigDecimal longitude, String category, int radius);
}
