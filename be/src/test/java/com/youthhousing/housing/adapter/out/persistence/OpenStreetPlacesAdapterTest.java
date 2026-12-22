package com.youthhousing.housing.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class OpenStreetPlacesAdapterTest {
    @Test
    void sortsByDistanceAndExcludesInvalidOrDistantLocations() {
        var data = JsonMapper.builder().build().readTree("""
            {"elements":[
              {"type":"node","id":1,"lat":37.508,"lon":127,"tags":{"name":"북쪽"}},
              {"type":"way","id":2,"center":{"lat":37.5,"lon":127.001},"tags":{"name":"East","name:ko":"동쪽"}},
              {"type":"node","id":3,"lat":37.51,"lon":127,"tags":{"name":"반경 밖"}},
              {"type":"node","id":4,"lat":127,"lon":37.5,"tags":{"name":"뒤집힌 좌표"}},
              {"type":"way","id":5,"tags":{"name":"좌표 누락"}}
            ]}
            """);
        var result = OpenStreetPlacesAdapter.places(data, "CS2", 37.5, 127, 1000);
        assertThat(result.items()).hasSize(2);
        assertThat(result.items().getFirst().name()).isEqualTo("동쪽");
        assertThat(result.items().getFirst().distanceMeters()).isBetween(87, 89);
        assertThat(result.items().getLast().distanceMeters()).isEqualTo(890);
    }
}
