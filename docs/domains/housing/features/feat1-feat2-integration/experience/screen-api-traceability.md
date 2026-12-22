# 화면별 API · 테이블 추적표 (사전 진입 `S-00A`·`S-00B` + 핵심 `S-01` ~ `S-08`)

| 화면 | 사용자 과업 | 호출 내부 API | 접근 테이블 (Write / Read) |
|---|---|---|---|
| `S-00A` 선택 조사 | 관심 지역·계약 형태·주택 유형을 탐색 초기값으로 선택하거나 건너뛴다. 명시적 저장 때만 선호 지역을 보존한다. | 선택 저장 시 `PUT /api/housing-profile`; 기준 안내 시 `GET /api/reference/median-income` | 선택 저장 시 Write: `user_profile`; 기준 안내 시 Read: `median_income_reference` |
| `S-00B` 탐색 방법 선택 | 지도 동 선택 또는 시군구 검색으로 `S-02` 탐색에 진입한다. 검색어와 좌표는 저장하지 않는다. | `GET /api/map/dong-clusters`, `GET /api/addresses/search`, `GET /api/map/dongs/{bjdCode}/transactions` | Read: `legal_dong`, `rent_stat`, `rent_transaction` |
| `S-01` 안심 홈 | 관심 주택·월 고정비·정책 추천·모집공고 현황과 개별 `asOf`를 병렬 확인한다. | `GET /api/home-cards`, `GET /api/policies/recommendations`, `GET /api/notices` | Read: `home_card`, `expense_analysis`, `policy`, `housing_notice`, `ingest_run` |
| `S-02` 지도·시세 탐색 | 지도 동 클러스터 클릭·실시간 `coord2RegionCode` 판별·주소 검색으로 거래와 건물을 확인한다. | `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search`, `GET /api/buildings/lookup` | Read: `legal_dong`, `rent_stat`, `rent_transaction`, `building_ledger` |
| `S-02A` 관심 주택 등록 드로어 | 선택한 동·주소의 계약 조건을 입력하고 저장 후 비교로 이동한다. | `POST/PATCH /api/home-cards` | Write: `building_ledger`, `home_card` |
| `S-03` 주변 거래 비교 & 건물 정보 | 내 집 대비 주변 실거래 분위(`p25/p50/p75`)와 건축물대장(주용도·연면적·사용승인일)을 대조한다. | `GET /api/home-cards/{id}`, `GET /api/home-cards/{id}/comparison`, `GET /api/buildings/lookup` | Read: `home_card`, `rent_stat`, `rent_transaction`, `building_ledger` |
| `S-04` 월 지출 계산 | 월세·관리비·대출원금·금리로 월 고정비를 계산·저장한다. AI 해설은 P2 선택 기능이다. | `POST /api/expenses/preview`, `GET/POST /api/home-cards/{id}/expenses` | Read: `home_card` / Write: `expense_analysis` |
| `S-05` 지원 프로필 | 기준중위소득 고시표를 참고해 나이·지역·가구·소득 구간을 선택 저장하거나 건너뛴다. | `GET /api/reference/median-income`, `GET/PUT /api/housing-profile` | Read: `median_income_reference` / Write: `user_profile` |
| `S-06` 정책·모집공고 추천 | 복지로 지자체/중앙 정책과 마이홈 임대/분양 공고를 소스별로 필터링하고 3상태 근거를 본다. | `GET /api/policies/recommendations`, `GET /api/policies/search`, `GET /api/notices` | Read: `user_profile`, `policy`, `policy_version`, `policy_rule`, `housing_notice`, `median_income_reference` |
| `S-07` 정책 상세 | 원문 4블록, 신청 단계(`applmetList`), 필요 서식(`basfrmList`), 공식 링크(`servDtlLink`)를 확인한다. | `GET /api/policies/{id}` | Read: `policy`, `policy_version`, `policy_resource` |
| `S-08` 모집공고 상세 | 마이홈 공공임대·분양 모집 일정과 임대조건, 공식 공고 URL을 확인한다. | `GET /api/notices/{id}` | Read: `housing_notice` |
| `S-09` 주거 상담 · P2 선택 | 우측 아래 버튼으로 열어 선택 지역·계산 월 부담·정책 후보의 가중 비교 근거를 묻는다. | 제안: `POST /api/advisor/ask` (미확정·기존 24+4 계약 외) | 서버가 승인된 스냅샷만 읽음; AI는 근거 설명, 자격 확정 금지 |


> **2026-12-14 추가 흐름:** [월 부담 시뮬레이터·조건 변경 비교](2026-12-14_v1.0_simulation-comparison-flow.md). 기존 화면·API 번호는 기본 계약이고 확장은 별도 정본을 따릅니다.
