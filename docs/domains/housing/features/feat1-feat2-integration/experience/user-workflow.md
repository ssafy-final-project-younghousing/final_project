# 사용자 워크플로우 & 트랜잭션 파이프라인 · Feature 1·2

## 1. 대표 사용자 여정

```text
[S-01 안심 홈]
   ├── S-00A 선택 조사(건너뛰기 가능) → S-00B 탐색 방식 선택
   │     ├─ 지도에서 직접 동 선택 ─┐
   │     └─ 시군구 입력 후 동 선택 ┴→ S-02 동 거래 탐색
   ├── Feature 1: 주거비 비교와 계산
   │     ├─ S-02 지도 탐색 · 주소 검색 · 건축물대장 조회
   │     ├─ S-02A 선택 지역 위에 등록 드로어 열기 → home_card 저장
   │     ├─ S-03 주변 실거래 분위 비교 (4종 주택유형 분리) + 건물 표제부 확인
   │     └─ S-04 월세·관리비·대출금·금리 계산 및 항목별 근거 확인
   │
   ├── Feature 2: 홈의 정책·공고 추천에서 바로 진입
   │     ├─ S-05 선택 프로필 입력 (기준중위소득 표 안내, 건너뛰기 허용)
   │     ├─ S-06 복지로 3상태 매칭 + 마이홈 임대·분양 공고 필터 (프로필 생략 가능)
   │     ├─ S-07 정책 상세(원문·신청단계·필요 서식 PDF/HWP)
   │     └─ S-08 모집공고 상세(일정·공급호수·공고 URL)
   ├── 선택 기능 P2: 어느 화면에서든 우측 아래 주거 상담 → S-09 패널
   │     └─ 선택 클러스터·월 부담·정책 후보를 사용자 중요도에 따라 비교하고 근거를 설명
   │
   └── Feature 3 계약 전환 (후속 개발자 B 경계)
         └─ HousingContext v1.1.0 (homeCardId, buildingLedgerId, expenseAnalysisId, policyRefs, housingNoticeRefs)
```

## 2. 트랜잭션 및 동기화 흐름

```text
[거래 수집 배치]
  ingest_run(active_source 락) → 국토부 XML(TX 밖) → 정규화(쉼표/패딩/lease_type/dedupe_hash+seq)
  → rent_transaction UPSERT + rent_stat 재집계 + ingest_run COMMIT → POST /internal/v1/cache/evict + 30s 워터마크

[정책·공고 수집 + Outbox + Chroma + 단조 CAS 원자 전환]
  복지로(이종 XML 파서)/마이홈 API 호출(TX 밖) → 자동규칙(rule_status='DONE') + content_hash 변경 시:
  TX1: policy_version(INDEXING, rule_status='DONE') + policy_resource + policy_rule + outbox_event(UPSERT_INDEX) COMMIT
  Worker: SKIP LOCKED 폴링(+5m 회수) → Chroma UPSERT → rag_index_job(SUCCEEDED) → index_status='DONE'
  TX2: rule_status='DONE' AND index_status='DONE' → 단조 CAS(row_version & active_version_no < :newNo) + RETIRE_INDEX 발행 COMMIT

[AI 요청 (트랜잭션 밖 추론)]
  comparison.sampleCount>=5·캐시(request_hash)·PII마스킹 → Python AI(8s) → 본문 파싱 AiNumericGuard → ai_analysis_log COMMIT
```

## 3. 예외 및 실패 격리 원칙
1. **외부 장애 격리**: F1 배치가 실패해도 F2 정책·공고 조회가 동작하며, Python AI 장애 시에도 거래 비교·월지출·정책 원문은 정상 응답한다.
2. **보수적 판단**: 거래 5건 미만은 판단 보류(`DEFERRED_INSUFFICIENT_DATA`), 비정형 정책 조건은 `REVIEW_REQUIRED`, AI 숫자 불일치는 `GUARDRAIL_BLOCKED`로 오판을 방지한다.
3. **기능별 세부 설계**: 14개 기능의 입력·정상·예외 42장면은 [feature-journeys.md](feature-journeys.md)를 정본으로 따른다. 화면 간 이동은 [시각화 사용자 흐름](../prd.html#prd-user-flow)에서 확인한다.


> **2026-12-14 추가 흐름:** [월 부담 시뮬레이터·조건 변경 비교](2026-12-14_v1.0_simulation-comparison-flow.md). 기존 화면·API 번호는 기본 계약이고 확장은 별도 정본을 따릅니다.
