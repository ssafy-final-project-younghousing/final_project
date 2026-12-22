package com.youthhousing.housing.application.service.market;

import java.math.BigDecimal;
import com.youthhousing.housing.application.port.in.market.NearbyPlacesUseCase;
import com.youthhousing.housing.application.port.out.market.NearbyPlacesPort;
import com.youthhousing.housing.application.result.market.NearbyPlaces;

public final class NearbyPlacesApplicationService implements NearbyPlacesUseCase {
    private final NearbyPlacesPort port;

    public NearbyPlacesApplicationService(NearbyPlacesPort port) {
        this.port = port;
    }

    @Override
    public NearbyPlaces nearby(BigDecimal latitude, BigDecimal longitude, String category, int radius) {
        return port.nearby(latitude, longitude, category, radius);
    }
}
