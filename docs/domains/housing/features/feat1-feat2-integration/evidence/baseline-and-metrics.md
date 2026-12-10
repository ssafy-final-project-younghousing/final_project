# Evidence & Baseline Metrics · Feature 1·2

| 항목 | 내용 |
|---|---|
| 방법 | 2026-12-08 실응답 API 전수 호출 + Swagger 2.0 정본 계측 + 기획서 대비 갭 분석 |
| 최고 등급 | A (API 10종 21개 표본 HTTP 200·업무 정상 + Swagger 정본 대조) |
| 범위 | Feature 1·2 외부 API 호출량·표본 건수·응답 구조 실측과 구현 후 측정 목표 |
| 용도 | 쿼터 보호(`15090532` 일 100건), 전남광주 코드 검증(`12xxx`), 부하/신뢰성 SLO 기준 |

## 1. 실측 기준선 (2026-12-08 API Probe Observed Baseline)

| 대상 | 실측치 (표본) | 설계 반영 사항 | 근거 파일 |
|---|---|---|---|
| 국토부 연립다세대 `15126473` (`202610`) | 종로 `11110` **130건**, 전남광주 동 `12210` **16건**·북 `12300` **13건**·광산 `12330` **30건** | 18태그, `dedupe_hash+occurrence_seq`, 개편코드 `12xxx` 확정 | [2026-12-08_external-api-full-audit.json](2026-12-08_external-api-full-audit.json) |
| 국토부 오피스텔 `15126475` (`202610`) | 종로 `11110` **130건** | 18태그, `offiNm`/`sggNm` 정규화 | [2026-12-08_external-api-full-audit.json](2026-12-08_external-api-full-audit.json) |
| 복지로 지자체 `15108347` (`040` 주거) | **54건**, `WLF00005420` 상세 24태그 | 목록 `servDtlLink`, `ctpvNm="전남광주통합특별시"`, 1:N 연락처/법령 | [2026-12-08_external-api-full-audit.json](2026-12-08_external-api-full-audit.json) |
| 복지로 중앙부처 `15090532` (`040` 주거) | **36건**(`청년월세 지원사업` 포함), `WLF00004661` 상세 21태그 | `applmetList`(7건)·`basfrmList`(2건) `policy_resource` 분리, 일 100건 쿼터 보호 | [2026-12-08_external-api-full-audit.json](2026-12-08_external-api-full-audit.json) |
| Kakao Local REST (`address`/`keyword`/`coord2regioncode`) | 3개 오퍼레이션 전부 **HTTP 200** | `b_code`/`bun`/`ji` 추출 확인, 좌표 미저장 | [2026-12-08_external-api-full-audit.json](2026-12-08_external-api-full-audit.json) |

## 2. 구현 후 목표 계측 지표 (Implementation Target SLOs)

| 지표 | 목표치 | 측정 환경 | 현재 상태 |
|---|---|---|---|
| `GET /api/map/dong-clusters` 응답 지연 | p95 <= 150ms (Caffeine 히트) / <= 400ms (cold) | k6 50 VU | 미구현 (`WAVE-7` 검증) |
| `GET /api/home-cards/{id}/comparison` 지연 | p95 <= 250ms | k6 50 VU | 미구현 (`WAVE-7` 검증) |
| AI 주거비·Q&A 추론 타임아웃 격리 | readTimeout 8s · 핵심 API 영향 0% | WireMock Fault + 장애 주입 | 미구현 (`WAVE-3/5` 검증) |
| `outbox_event` → RAG 색인 지연 | p95 <= 30s (정상) · `DEAD_LETTER` 0건 | Testcontainers + Worker | 미구현 (`WAVE-5` 검증) |
