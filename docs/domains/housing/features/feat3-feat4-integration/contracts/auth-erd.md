# 인증 ERD · 사용자와 Refresh 토큰 (MySQL 8.4)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-11` |
| 근거 | API 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) `Auth`·`Users` 태그, [보안·신뢰성·테스트](../../../../../engineering/security-reliability-testing.md) 1.1 Principal 계약, [Feature 1·2 ERD](../../feat1-feat2-integration/contracts/mvp-erd.md) 머리말("`users`는 개발자 B/공통 Auth 모듈 소유") |

공통 Auth 모듈이 소유하는 테이블 2개다. 지금까지 어느 ERD에도 정의가 없었다. 카카오 소셜 로그인 후 자체 Access JWT(Bearer, `exp` ≤ 1시간)를 발급하고, Refresh 토큰은 HttpOnly 쿠키로 내려 이 테이블에 해시로만 보관한다.

## 관계

```text
users  1 ──o< N  refresh_token      (물리 FK, 같은 모듈 소유)
users  1 ──o< N  home_card, user_profile, ai_analysis_log …   (Feature 1·2, user_id 논리 참조)
```

Feature 3·4 테이블은 `user_id`를 갖지 않고 `home_card.user_id`를 거쳐 소유자를 확인한다 (`DEC-41`).

## 테이블 정의

### `users` 사용자

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `user_id` | `BIGINT UNSIGNED` | N | JWT `sub` 클레임 값 |
| | `provider` | `VARCHAR(20)` | N | `KAKAO` (다른 소셜 로그인을 붙일 때 값 추가) |
| | `provider_user_id` | `VARCHAR(64)` | Y | 카카오 회원번호. 탈퇴 시 `NULL`로 지움 |
| | `nickname` | `VARCHAR(50)` | N | 카카오 닉네임. 동의하지 않았으면 서버 기본값 |
| | `profile_image_url` | `VARCHAR(500)` | Y | |
| | `last_login_at` | `DATETIME(6)` | N | |
| | `deleted_at` | `DATETIME(6)` | Y | 탈퇴 시각 |
| | `created_at` | `DATETIME(6)` | N | |
| | `updated_at` | `DATETIME(6)` | N | |

### `refresh_token` Refresh 토큰

| 키 | 컬럼 | 타입 | NULL | 설명 |
|---|---|---|---|---|
| PK | `token_id` | `BIGINT UNSIGNED` | N | |
| FK | `user_id` | `BIGINT UNSIGNED` | N | |
| | `token_hash` | `CHAR(64)` | N | 토큰 원문의 SHA-256. 원문은 저장하지 않음 |
| | `family_id` | `CHAR(36)` | N | 로그인 한 번에서 이어지는 교체 체인 ID (UUID) |
| | `expires_at` | `DATETIME(6)` | N | 발급 + 14일 |
| | `revoked_at` | `DATETIME(6)` | Y | 교체·로그아웃·탈퇴·재사용 감지로 무효화된 시각 |
| | `replaced_by_token_id` | `BIGINT UNSIGNED` | Y | 교체로 새로 발급된 토큰 |
| | `created_at` | `DATETIME(6)` | N | |

## 제약과 동작

| 대상 | 규칙 |
|---|---|
| `users` | `UNIQUE (provider, provider_user_id)`. 탈퇴 시 `provider_user_id = NULL`로 지워, 같은 카카오 계정으로 다시 가입하면 새 `user_id`가 생긴다 (MySQL UNIQUE는 NULL 중복 허용) |
| 로그인 | `provider_user_id`로 활성 사용자 조회 → 없으면 새로 만들고 `isNewUser = true`. 새 `family_id`로 Refresh 토큰 발급 |
| 재발급 (`POST /api/auth/refresh`) | 쿠키 토큰의 해시로 조회. 유효하면 `revoked_at`을 채우고 같은 `family_id`로 새 토큰을 발급해 `replaced_by_token_id`에 연결 (rotation) |
| 재사용 감지 | 이미 `revoked_at`이 있는 토큰이 들어오면 탈취로 보고 **해당 사용자의 활성 토큰을 모두 무효화**하고 `401 AUTH_REFRESH_INVALID` |
| 로그아웃 | 현재 토큰의 `revoked_at`을 채우고 쿠키를 지움. 토큰이 없거나 이미 무효여도 `204` |
| 탈퇴 (`DELETE /api/users/me`) | 한 트랜잭션에서 `users.deleted_at` 설정, `provider_user_id`·`profile_image_url`을 `NULL`로, `nickname`을 `탈퇴한 사용자`로 바꾸고 활성 토큰을 모두 무효화. 커밋 후 카카오 연결 끊기(unlink)를 호출하고 탈퇴 이벤트를 발행. 각 기능의 데이터 정리는 이벤트를 받은 쪽에서 처리 ([보안 문서](../../../../../engineering/security-reliability-testing.md) 1.1) |
| Access JWT 검증 | 서명·`exp`만 확인하고 DB를 조회하지 않음. 탈퇴 직후 최대 1시간은 기존 Access 토큰이 유효할 수 있음 (만료 시간으로 제한) |
| 정리 | 만료 후 30일이 지난 `refresh_token` 행은 배치로 삭제 (**제안**) |

### Feature 3·4의 탈퇴 이벤트 처리 (**제안**)

탈퇴 이벤트를 받으면 사용자의 계약(`lease`)을 논리 삭제한다. Feature 1이 보존 기간이 끝나 `home_card`를 물리 삭제하는 시점에, 그 집 카드에 연결된 계약과 하위 기록(이력·체크·반환·상담)도 함께 물리 삭제한다. 보존 기간 값은 Feature 1 정책을 따른다.

## DDL 초안

```sql
CREATE TABLE users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  provider VARCHAR(20) NOT NULL,
  provider_user_id VARCHAR(64) NULL,
  nickname VARCHAR(50) NOT NULL,
  profile_image_url VARCHAR(500) NULL,
  last_login_at DATETIME(6) NOT NULL,
  deleted_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_users_provider (provider, provider_user_id),
  CONSTRAINT ck_users_provider CHECK (provider IN ('KAKAO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refresh_token (
  token_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  family_id CHAR(36) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  revoked_at DATETIME(6) NULL,
  replaced_by_token_id BIGINT UNSIGNED NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (token_id),
  UNIQUE KEY uk_refresh_token_hash (token_hash),
  KEY ix_refresh_token_user_active (user_id, revoked_at),
  KEY ix_refresh_token_expires (expires_at),
  CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_refresh_token_replaced FOREIGN KEY (replaced_by_token_id) REFERENCES refresh_token(token_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

## 비밀값

`KAKAO_REST_API_KEY`(이미 `.env.example`에 있음), `KAKAO_CLIENT_SECRET`(선택), `AUTH_JWT_SECRET`은 `.env` 또는 배포 Secret Manager에만 둔다. 허용 `redirectUri` 목록은 설정값으로 관리한다.
