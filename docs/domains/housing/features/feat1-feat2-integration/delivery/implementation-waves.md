# 독립 구현 Wave 계획 · Feature 1·2 (`WAVE-1` ~ `WAVE-7`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` (계획 채택 · 애플리케이션 미구현) |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 계약 기준 | [17테이블 ERD](../contracts/mvp-erd.md), [API 계약](../contracts/api-and-data-contracts.md), [인프라·배포](../../../../../infrastructure/observability-and-deployment.md) |

| Wave | 목표 | 선행 | 소유 모듈 | 완료 기준 (수용 게이트) |
|---|---|---|---|---|
| `WAVE-1` | **공공 API 5종 활용신청(`G-1`~`G-4`) · `.github/workflows/` CI 기본 게이트(`check_docs`, `${}`, Flyway) · `V1`~`V6` · 시드** | 없음 | `dong-master`, `ingest-core`, `Infra` | `verify_housing_api_fields.py` 10개 API `SUCCESS` · `.github/workflows/` CI 통과 · Testcontainers MySQL DDL/`CHECK`/`UMD` 통과 |
| `WAVE-2` | **F1 지도·주소·건축HUB(다중표제부 upsert)·카드(`PATCH`) · 4종 실거래(`lease_type` 분리) & Cache Evict** | `WAVE-1` | `market`, `building`, `home-card` | 전월세 4종 멱등 적재 · Web↔Batch `/internal/v1/cache/evict` + 30s 워터마크 검증 · `home_card` IDOR/`409` 테스트 |
| `WAVE-3` | **F1 주변 비교(단독/다가구 동 전체 분포) · 월 지출(`BigDecimal`) · Python AI & 본문 파싱 `AiNumericGuard`** | `WAVE-2` | `expense`, `ai-gateway`, Python AI | `comparison.sampleCount<5` AI 보류 · 원리금균등/거치이자 · PII 마스킹 + `GUARDRAIL_BLOCKED` 회귀 테스트 |
| `WAVE-4` | **F2 선택 프로필(다중지역) · 복지로 이종 XML 파서(`15108347`/`15090532`) · 자동규칙 · 전국 매칭** | `WAVE-1` | `profile`, `policy` | `15090532` 36건 쿼터(`api_call_count`) 보호 · `applmetList`/`basfrmList` 적재 · 3상태 & 전국 정책 단위 테스트 |
| `WAVE-5` | **F2 마이홈 `active_snapshot_json` 격리 · Outbox(`+5m` 회수) · Chroma(`RETIRE_INDEX`) · 단조 CAS · AI Q&A** | `WAVE-4` | `notice`, `outbox-rag`, `ai-gateway`, Python RAG | 단조 `active_version_no` CAS · Chroma `target_id==targetVersionId` 하드 필터 · `DEAD_LETTER` 복구 테스트 |
| `WAVE-6` | **React SPA 8화면(`S-01`~`S-08`) · 통합 홈 · F3 `HousingContext v1.1.0`(In-Process Port) · 장애 격리** | `WAVE-3`, `WAVE-5` | Frontend, Integration | 8화면 E2E · `groupByPblanc` 공고 목록 · Python AI/배치 장애 시 코어 기능 유지 · 차감 미발생 회귀 |
| `WAVE-7` | **관측성 · MySQL/Chroma 디스크 알람 · MySQL `EXPLAIN` 게이트 · k6 부하 · 운영 런북 드릴** | `WAVE-6` | `common`, Infra | `EXPLAIN` 풀스캔 0건 · `dong-clusters` p95 <= 150ms(캐시)/400ms(cold) · Chroma/Flyway Runbook 드릴 |
