package com.youthhousing.auth.persistence;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** users 테이블 한 행 (V300). 시각은 UTC. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRow {
    private Long userId;
    private String provider;
    private String providerUserId;
    private String nickname;
    private String profileImageUrl;
    private LocalDateTime lastLoginAt;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
