# Evidence & Baseline Metrics · Feature 1

실응답 검증 원본과 기획서 대비 갭 매트릭스 정본은 [`../../feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.md`](../../feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.md)를 따른다.

| 대상 | 2026-12-08 검증 결과 | 구현 후 목표 지표 |
|---|---|---|
| `15126473` 연립다세대 | **HTTP 200** (종로 130건, 전남광주 `12210~12330` 16/13/30건) | 재수집 시 중복 row 0 증가 |
| `15126475` 오피스텔 | **HTTP 200** (종로 130건, `offiNm`/`sggNm` 확인) | `rent_stat` 재집계 정확도 100% |
| `Kakao Local` 3종 | **HTTP 200** (`address`/`keyword`/`coord2regioncode`) | `GET /api/map/dong-clusters` p95 <= 150ms(캐시) |
| `15134735` 건축HUB | Swagger A 78필드 확인 (위반 필드 없음) · 게이트 `G-1` | 30일 TTL 캐시 히트율 모니터링 |
| `15126472`·`15126474`·`15077871` | Swagger A 확인 · 게이트 `G-3` | `GET /api/home-cards/{id}/comparison` p95 <= 250ms |
