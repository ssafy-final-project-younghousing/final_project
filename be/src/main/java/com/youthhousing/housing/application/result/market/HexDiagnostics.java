package com.youthhousing.housing.application.result.market;

/** 실시간 공간 캐시 HUD와 발표 검증을 위한 서버 관측 지표. */
public record HexDiagnostics(
    int requestedCells,
    int l1HitCells,
    int l2HitCells,
    int computedCells,
    int dbQueries,
    int estimatedLegacyQueries,
    long elapsedMs,
    String cacheTier,
    boolean singleFlightShared,
    String dataVersion,
    String etag) {}
