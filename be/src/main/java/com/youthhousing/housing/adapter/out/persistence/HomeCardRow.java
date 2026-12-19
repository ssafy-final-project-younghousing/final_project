package com.youthhousing.housing.adapter.out.persistence;

import java.time.Instant;

public record HomeCardRow(
    Long id,
    Long userId,
    String payload,
    String requestHash,
    String idempotencyKey,
    Instant createdAt,
    Instant updatedAt,
    Instant deletedAt) {}
