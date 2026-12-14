package com.youthhousing.auth.persistence;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** refresh_token 테이블 한 행 (V300). tokenHash는 토큰 원문의 SHA-256(hex)이다. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefreshTokenRow {
    private Long tokenId;
    private Long userId;
    private String tokenHash;
    private String familyId;
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private Long replacedByTokenId;
    private LocalDateTime createdAt;
}
