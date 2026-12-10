# 통합 PRD 결정 로그 · Feature 1·2 (`DEC-01` ~ `DEC-20`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` (설계 채택 · 2026-12-08 10개 외부 API 전수 감사 및 기획서 초안 정합성 반영) |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 근거 | [2026-12-08 외부 API 전수 감사](../evidence/2026-12-08_external-api-full-audit.md), [시스템 아키텍처](../../../../../architecture/system-architecture.md) |

| ID | 주제 | 채택 결정 | 상태 |
|---|---|---|---|
| `DEC-01` | F1 실거래 4종 수용 | 연립다세대·오피스텔·단독/다가구·아파트(`15126473`~`15126475`, `15126472`)를 모두 HTTP 200 표본으로 확인하고 `totalFloorAr` 차이를 분리 수용 | 채택 · 4종 실응답 검증 |
| `DEC-02` | 트랜잭션 경계 | 모든 외부 공공 API·Kakao·Python AI 호출은 DB 트랜잭션 밖에서 실행하고 정규화 저장/업서트만 짧은 로컬 트랜잭션으로 커밋 | 채택 · 미구현 |
| `DEC-03` | 실거래 중복 방지·링크 선점 | 거래 XML에 외부 ID가 없으므로 12속성 `dedupe_hash`+`occurrence_seq` 복합 UK(`uk_rent_dedupe`) 채택; 복지로 `servDtlLink`는 목록 응답에서 필수 추출 | 채택 · 실응답 검증 |
| `DEC-04` | F2 3소스 공통 모델 | 복지로 지자체(`15108347`)·중앙(`15090532`)은 `policy`+`policy_version`+`policy_resource`+`policy_rule`로, 마이홈(`15108420`) 공고는 성격 분리 원칙에 따라 `housing_notice`로 수용 | 채택 · 복지로 실검증 / 마이홈 `G-2` |
| `DEC-05` | 선택 프로필·3상태·기준중위소득 | 정확 소득(원) 미저장; `median_income_reference` 고시표로 소득 구간 환산 제공; 자유 텍스트 조건과 마이홈 공고는 탈락 단정 없이 `REVIEW_REQUIRED`로 표시 | 채택 · 실응답 검증 |
| `DEC-06` | 모듈 경계·개발자 분담 | Spring Boot 모듈러 모놀리스 12개 세부 모듈(개발자 A) + Python FastAPI AI/RAG 서비스; F3/F4(개발자 B)와는 `auth_user_id` 및 `HousingContext v1.1.0`만 공유 | 채택 · 미구현 |
| `DEC-07` | 장애 격리와 부분 성공 | F1/F2/Python AI 장애 상호 격리; 배치 부분 실패 시 `PARTIAL_FAILED`로 성공 건 보존 및 마지막 정상 `asOf` (`STALE`) 응답 | 채택 · 미구현 |
| `DEC-08` | 지원금 자동 차감 보류 | 복지로·마이홈 모두 구조화된 월 지원액 필드가 없으므로 임의 차감 API 미제공; 월 고정비 계산과 지원 후보 안내를 분리 표시 | 채택 · 실응답 검증 |
| `DEC-09` | 건축HUB 건물정보 통합 | `15134735` 표제부/총괄/전유면적을 `building_ledger` 30일 TTL 캐시로 연동하되, Swagger상 **위반건축물 필드 전무**를 확인했으므로 임의 배지 금지 및 직접 확인 안내만 제공 | 채택 · Swagger A / `G-1` |
| `DEC-10` | 전 범주 채택 명시 | 14개 세부 기능(`F1-FEAT-01~06`, `F2-FEAT-01~06`, `INT-FEAT-01~02`)과 8개 웹 화면(`S-01~S-08`) 모두 채택 설계(선택 UI 아님) | 채택 · 미구현 |
| `DEC-11` | F3 전달 계약 확장 | `HousingContext v1.1.0`으로 `homeCardId`, `buildingLedgerId`, `expenseAnalysisId`, `policyRefs`, `housingNoticeRefs` 최소 참조 전달(15분 TTL, 서버 재검증) | 채택 · 미구현 |
| `DEC-12` | 17테이블 ERD & Flyway 순서 | 4대 도메인 17개 테이블 정식 DDL(`utf8mb4_0900_ai_ci`) 확정; `policy ↔ policy_version` 순환 FK는 `V6` 별도 마이그레이션으로 분리 | 채택 · 미구현 |
| `DEC-13` | 웹 지도 탐색·좌표 미저장 | 공공 `legal_dong`(`SGIS/VWorld` `UMD` 중심점 `CHECK` 강제) + Kakao Map JS SDK 동 클러스터 + 클릭 시 실시간 `coord2RegionCode`. 카카오 `(x,y)` 좌표 DB 저장 절대 금지 | 채택 · REST 200 검증 / `G-4` |
| `DEC-14` | 카카오 REST 키 검증 완료 및 오진 정정 | 2026-12-08 `address.json`/`keyword.json`/`coord2regioncode.json` 3종 HTTP 200 확인; `b_code`/`bun`/`ji`로 건축HUB 5개 키 생성 확인; 과거 401 대기 및 `region_3depth_name` 누락 오진 폐기 | 완료 · 2026-12-08 실검증 |
| `DEC-15` | 광주 개편 `LAWD_CD` 실증 | `전남광주통합특별시` 개편 코드 `12210`~`12330`이 국토부 실거래·카카오·마이홈 코드표에서 일치함을 실응답(`16/13/30`건)으로 확인(`29xxx` 폐기) | 완료 · 2026-12-08 실검증 |
| `DEC-16` | 월 지출 대출금·금리 공식 | `expense_analysis`에 대출원금·연금리·상환방식(`INTEREST_ONLY`/`EQUAL_P_I`/`MANUAL`)·기간을 수용하고 서버 `BigDecimal` 표준 공식으로 월 고정비 합산 | 채택 · 미구현 |
| `DEC-17` | 사전 집계 + 로컬 캐시 + InnoDB 락 (ADR-0004) | `rent_stat` 사전 집계 + `ingest_run.active_source` 생성 컬럼 InnoDB 배타 락 + Batch→Web `/internal/v1/cache/evict` + 30초 워터마크 무효화로 시작하고, 다중 인스턴스/병목 시에만 Redis 승격 | 채택 · 미구현 |
| `DEC-18` | Transactional Outbox + Chroma + 단조 CAS | `outbox_event` (`SKIP LOCKED` + 5m 회수) → Chroma 색인 (`target_id == targetVersionId` 하드 필터) 완료 후 자동 `rule_status=DONE` + 단조 `active_version_no` CAS 전환 및 구버전 `RETIRE_INDEX` 발행 | 채택 · 미구현 |
| `DEC-19` | AI 주거비 분석 가드레일 | `comparison.sampleCount < 5`이면 LLM 호출 차단(`DEFERRED_INSUFFICIENT_DATA`), 호출 시 결정론적 본문 파싱 `AiNumericGuard` 실패하면 `GUARDRAIL_BLOCKED`로 AI 텍스트 숨김 | 채택 · 미구현 |
| `DEC-20` | AI 공고 원문 Q&A 인용 강제 | `policy_resource`(`applmetList`/`basfrmList` 등)와 벡터 청크 기반 원문 인용·서식 링크만 반환하며 법적·수급 확정 판단 금지 | 채택 · 미구현 |
