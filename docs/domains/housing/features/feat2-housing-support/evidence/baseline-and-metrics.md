# Evidence & Baseline Metrics · Feature 2

실응답 검증 원본과 갭 매트릭스 정본은 [`../../feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.md`](../../feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.md)를 따른다.

| 대상 | 2026-12-08 검증 결과 | 설계 및 쿼터/SLO 기준 |
|---|---|---|
| `15108347` 복지로 지자체 | **HTTP 200** (주거 `040` 54건, `WLF00005420` 24태그, `ctpvNm="전남광주통합특별시"`) | 목록 `servDtlLink` 필수 추출, `lastModYmd`+`content_hash` 변경 감지 |
| `15090532` 복지로 중앙부처 | **HTTP 200** (주거 `040` 36건, `WLF00004661` `applmetList` 7·`basfrmList` 2건) | **개발 일 100건 한도** 내 36건 전수 점검(`<= 37/일`) · `api_call_count` 경고 |
| `15108420` 마이홈 모집공고 | Swagger A (임대 32·분양 27필드) · 게이트 `G-2` | 활용신청 후 `rentGtn`/`mtRntchrg` 단위 실측(`amount_unit_verified`) |
| `outbox_event` → RAG 색인 | 미구현 (`WAVE-5`) | 색인 p95 <= 30s · `DEAD_LETTER` 0건 목표 |
