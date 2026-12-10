# Decision Log · Feature 1 (`feat1-market-expense`)

| ID | 주제 | 채택 결정 | 통합 ID | 상태 |
|---|---|---|---|---|
| `DEC-01` | 실거래 4종 수용 | 연립다세대(`15126473`)·오피스텔(`15126475`)·단독/다가구(`15126472`, `totalFloorAr`)·아파트(`15126474`) 모두 `rent_transaction`에 수용하고 비교 기준을 분리한다. | `DEC-01` | 채택 · 2종 실검증 / 2종 `G-3` |
| `DEC-02` | 트랜잭션 경계 | 외부 API·카카오·Python AI 호출은 DB 트랜잭션 밖에서 실행하고 로컬 저장/업서트만 짧게 커밋한다. | `DEC-02` | 채택 · 미구현 |
| `DEC-03` | 실거래 중복 키 | XML 고유 ID 부재로 `dedupe_hash + occurrence_seq` 복합 고유키 `uk_rent_dedupe`를 사용한다. | `DEC-03` | 채택 · 실응답 검증 |
| `DEC-09` | 건축HUB 연동 | `15134735` 표제부를 `building_ledger` 30일 캐시로 연동하되 위반건축물 필드가 없으므로 임의 배지를 금지한다. | `DEC-09` | 채택 · Swagger A / `G-1` |
| `DEC-13` | 지도 & 좌표 미저장 | 공공 `legal_dong` 중심좌표 + Kakao Map JS SDK + 실시간 `coord2RegionCode` 사용, 카카오 `(x,y)` 저장 금지. | `DEC-13` | 채택 · REST 200 / `G-4` |
| `DEC-14` | 카카오 주소 추출 | `address.json` 200 응답에서 `b_code`/`bun`/`ji` 추출 확인(과거 `401`·`region_3depth_name` 오진 폐기). | `DEC-14` | 완료 · 실검증 |
| `DEC-15` | 광주 개편 코드 | 전남광주 개편 코드 `12210`~`12330`을 국토부 실거래 실응답으로 확정했다. | `DEC-15` | 완료 · 실검증 |
| `DEC-16` | 월 지출 대출 공식 | `expense_analysis`에 대출원금·연금리·상환방식을 수용하고 `BigDecimal`로 계산한다. | `DEC-16` | 채택 · 미구현 |
| `DEC-17` | 사전 집계·로컬 캐시·배치 락 | `rent_stat` + `ingest_run.active_source` InnoDB 배타 락 + Batch→Web `/internal/v1/cache/evict` + 30s 워터마크로 시작한다(ADR-0004). | `DEC-17` | 채택 · 미구현 |
| `DEC-19` | AI 가드레일 | `comparison.sampleCount < 5` AI 호출 차단 및 본문 파싱 `AiNumericGuard` 실패 시 AI 텍스트를 숨긴다. | `DEC-19` | 채택 · 미구현 |
