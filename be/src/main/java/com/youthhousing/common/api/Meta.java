package com.youthhousing.common.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(name = "Meta", requiredProperties = {"requestId", "status"})
public record Meta(
        @Schema(description = "요청 추적 ID. 응답 헤더 X-Request-Id와 같습니다.", format = "uuid")
        String requestId,
        @Schema(description = "응답 데이터의 기준 시각. 캐시나 외부 데이터를 쓰지 않으면 null.", types = {"string", "null"}, format = "date-time")
        Instant asOf,
        @Schema(description = "STALE은 오래된 캐시, DEGRADED는 일부 기능 장애 상태에서 만든 응답입니다.")
        Status status) {

    public enum Status { NORMAL, STALE, DEGRADED }

    public static Meta normal() {
        return new Meta(RequestIds.current(), null, Status.NORMAL);
    }
}
