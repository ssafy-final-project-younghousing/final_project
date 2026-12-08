# Implementation Waves · Feature 1 (`WAVE-1` ~ `WAVE-3`, `WAVE-6` ~ `WAVE-7`)

| Wave | 목표 | 선행 | 소유 모듈 | 게이트 |
|---|---|---|---|---|
| `WAVE-1` | `15134735`·`15126472`·`15126474`·`15077871` 활용신청(`G-1`/`G-3`/`G-4`) + `.github/workflows/` CI · Flyway `V1`~`V2` | 없음 | `dong-master`, `ingest-core` | 10 API `SUCCESS`, CI·DDL 통과 |
| `WAVE-2` | 지도·주소·건축HUB 캐시·`home_card`(`PATCH`)·국토부 4종(`lease_type`)·Cache Evict | `WAVE-1` | `market`, `building`, `home-card` | 재실행 0 중복, `409`/IDOR 404 |
| `WAVE-3` | 4종 비교(단독/다가구 동 전체)·월지출(`BigDecimal`)·AI(`comparison<5` 보류·`AiNumericGuard`) | `WAVE-2` | `expense`, `ai-gateway` | 표본<5 보류, 본문 숫자 후검증 |
| `WAVE-6` | React `S-02`~`S-04` · F3 `HousingContext v1.1.0` 연동 | `WAVE-3` | Frontend, Integration | 8화면 E2E, 차감 미발생 |
| `WAVE-7` | 관측성(`X-Request-Id`/Micrometer) · KST 쿼터 추적 · `EXPLAIN`/k6 부하 게이트 | `WAVE-6` | `common`, Infra | `EXPLAIN` 풀스캔 0, `dong-clusters` p95 <= 150ms |
