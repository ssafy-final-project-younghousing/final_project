package com.youthhousing.housing.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import com.youthhousing.housing.adapter.in.web.market.NearbyPlacesController;
import com.youthhousing.housing.application.port.in.market.NearbyPlacesUseCase;
import com.youthhousing.housing.application.result.market.NearbyPlaces;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NearbyPlacesController.class)
class NearbyPlacesControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean NearbyPlacesUseCase places;

    @Test
    void returnsEmptySearchWithoutInventedFacilities() throws Exception {
        when(places.nearby(any(), any(), any(), anyInt()))
            .thenReturn(new NearbyPlaces("SW8", List.of(), false, "KAKAO_LOCAL"));
        mvc.perform(get("/api/places/nearby").param("latitude", "37.48").param("longitude", "126.93"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items").isEmpty())
            .andExpect(jsonPath("$.data.source").value("KAKAO_LOCAL"));
    }

    @Test
    void acceptsApartmentCategoryWithOpenStreetSource() throws Exception {
        when(places.nearby(any(), any(), any(), anyInt()))
            .thenReturn(new NearbyPlaces("APT", List.of(), false, "OPENSTREETMAP"));
        mvc.perform(get("/api/places/nearby").param("latitude", "36.3278")
                .param("longitude", "127.3957").param("category", "APT"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.category").value("APT"))
            .andExpect(jsonPath("$.data.source").value("OPENSTREETMAP"));
    }

    @Test
    void rejectsUnsupportedCategoryRadiusAndCoordinatesBeforeProviderCall() throws Exception {
        for (String invalid : List.of("category=WRONG", "radius=50000", "latitude=0", "longitude=0")) {
            String query = "latitude=37.48&longitude=126.93&category=SW8&radius=1000";
            String key = invalid.split("=")[0];
            query = query.replaceAll(key + "=[^&]+", invalid);
            mvc.perform(get("/api/places/nearby?" + query)).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(places);
    }
}
