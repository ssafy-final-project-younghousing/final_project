# 화면 정의서 · Feature 1·2 (사전 진입 `S-00A`·`S-00B` + 핵심 `S-01` ~ `S-08`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 플랫폼 | React SPA Responsive Web (1440px Desktop Workspace Primary + 390px Mobile Adaptive) |
| 와이어프레임 | [`사용자 흐름`](../prd.html#prd-user-flow) · [`화면 설계`](../prd.html#prd-wireframes) |

---

## 1. Anti-Slop 공통 UI 원칙

### 화면·기능 코드 읽는 법

`S`는 Screen(화면)이다. `S-02`는 두 번째 핵심 화면, `S-02A`는 지도에서 동·주소를 선택한 뒤 오른쪽 정보 패널의 **‘내 집 등록하기’ 버튼을 눌러 여는 관심 주택 등록 패널**이다. 별도 페이지로 이동하지 않으며, 닫기·배경 클릭·Esc로 지도에 돌아가고 저장하면 `S-03` 거래 비교로 이동한다. `F1`은 지도·거래·지출, `F2`는 정책·공고, `FEAT`는 기능을 뜻한다. 예를 들어 `F2-FEAT-02`는 F2 영역의 두 번째 기능인 정책 수집·버전 전환이다. 이 코드는 우선순위나 사용자 화면 번호가 아니다.

- **92% 뉴트럴 잉크/화이트 + 단일 포인트 Cobalt(`#1D4ED8`)**: 배경 `#F5F5F3`, 서피스 `#FFFFFF`, 헤어라인 `#E5E5E2`, 주버튼 `#111318`, 활성 지도 핀·내 집 마커·포커스 링에만 `#1D4ED8` 사용.
- **가독성 및 접근성**: 본문 ≥ 15px, 메타/배지 **≥ 13px**, 수치 `tabular-nums`, 한국어 `word-break: keep-all`, 버튼 최소 높이 40px, 오류 발생 시 사용자 입력값 보존.

---

## 2. 사전 진입 화면 (선택)

| 화면 | 경로 | 목적 | 연결 API | 핵심 상태 |
|---|---|---|---|---|
| `S-00A` 집 찾기 전 간단 조사 | `/start` | 관심 지역·주택 유형·계약 형태를 탐색 초기값으로 사용한다. 건너뛰기를 허용하고 명시적으로 저장할 때만 선호 지역을 보존한다. | 선택 저장 시 `PUT /api/housing-profile`; 기준 안내 시 `GET /api/reference/median-income` | Empty / Normal / Error |
| `S-00B` 탐색 방법 선택 | `/explore` | 지도에서 동을 고르거나 시군구를 검색한다. 두 경로는 `S-02` 거래 탐색으로 합류한다. | `GET /api/map/dong-clusters`, `GET /api/addresses/search`, `GET /api/map/dongs/{bjdCode}/transactions` | Empty / Normal / Error |

사전 진입 화면은 [`user-input-and-boundaries.md`](../contracts/user-input-and-boundaries.md)의 입력·저장 경계를 따른다. 핵심 구현 화면 수는 아래 8개로 유지한다.

## 3. 8개 핵심 화면 카탈로그

| 화면 | 경로 · 소속 | 목적 | 연결 API | 핵심 상태 |
|---|---|---|---|---|
| `S-01` 안심 홈 | `/` · 통합 | F1(집·월지출·AI 요약)과 F2(추천 정책·모집공고) 독립 진입과 `asOf`·장애 격리 상태 표시 | `GET /api/home-cards`, `GET /api/policies/recommendations`, `GET /api/notices` | Empty / Normal / Degraded |
| `S-02` 지도·시세 탐색 | `/map` · F1 | 웹 지도 동 클러스터 핀(4유형·임차유형 토글), 주소 검색, 선택 지역의 실거래·건축물 요약. 등록은 `S-02A` 드로어에서 수행 | `GET /api/map/dong-clusters`, `GET /api/map/dongs/{bjdCode}/transactions`, `GET /api/addresses/search`, `GET /api/buildings/lookup` | Empty / Loading / Normal / Insufficient |
| `S-03` 주변 거래 비교 & 건물 정보 | `/cards/{id}/comparison` · F1 | 동일 동·유형·`lease_type`·면적 실거래 분위(전용 3종 ±10% / 단독·다가구 동 전체 분포) + 건축HUB 표제부 요약 | `GET /api/home-cards/{id}`, `GET /api/home-cards/{id}/comparison`, `GET /api/buildings/lookup` | Loading / Normal / Insufficient / Stale |
| `S-04` 월 지출 계산 | `/cards/{id}/expenses` · F1 | 월세·관리비·대출원금·연금리·상환방식의 항목별 계산 결과와 입력 근거 | `POST /api/expenses/preview`, `GET/POST /api/home-cards/{id}/expenses` | Empty / Normal / Error |
| `S-05` 지원 프로필 | `/profile` · F2 | 나이·생년·지역(`전남광주` 정합)·가구형태·가구원수·소득구간(기준중위소득 고시표 안내) 입력 및 건너뛰기 | `GET /api/reference/median-income`, `GET/PUT /api/housing-profile` | Empty / Normal / Error |
| `S-06` 정책·모집공고 통합 추천 | `/policies` · F2 | 복지로(중앙 36·지자체 54) + 마이홈(임대·분양) 필터, 3상태 점 표식(`LIKELY`/`REVIEW_REQUIRED`/`NOT_ELIGIBLE`), 키워드 검색 | `GET /api/policies/recommendations`, `GET /api/policies/search`, `GET /api/notices` | Loading / Normal / Empty / Stale |
| `S-07` 정책 상세 | `/policies/{id}` · F2 | 원문 4블록(`tgtrDtlCn` 등) + 신청단계(`applmetList`) + 필요 서식(`basfrmList` PDF/HWP) + 공식 링크 | `GET /api/policies/{id}` | Normal / SourceMissing |
| `S-08` 공공주택 모집공고 상세 | `/notices/{id}` · F2 | 마이홈 모집일정·공급호수·임대조건·단위 검증 고지·공식 URL | `GET /api/notices/{id}` | Normal / UnitUnverified |

`S-02A` 관심 주택 등록은 `S-02` 위에 열리는 우측 드로어다. 주소·유형·계약 형태·전용면적·보증금·월세·관리비·카드 이름을 확인한 뒤 `POST/PATCH /api/home-cards`로 저장한다. 저장 후 `S-03` 전체 화면으로 이동한다. 드로어는 클릭·키보드로 열며 호버만으로 중요한 계약 입력을 노출하지 않는다. `S-03` 거래 비교와 `S-04` 지출 분석은 표·계산·상태 정보가 많아 전체 화면을 유지한다.

### 선택 기능 표본: `S-09` 전역 주거 상담 (P2 · 미구현)

핵심 8화면에 포함하지 않는다. 각 화면 우측 아래 **‘주거 상담 열기’** 버튼을 누르면 현재 화면 위에 상담 패널이 열리고, 닫으면 이전 화면으로 돌아간다. 지도에서 선택한 클러스터·서버가 계산한 월 부담·정책 후보를 가져와 사용자가 정한 중요도(예: 월 부담 50, 정책 후보 30, 거래 근거 20; 합계 100)에 따라 비교한다. 정책 자격이나 좋은 거주지역을 AI가 단독으로 판정하지 않는다. 서버가 계산한 후보 순위의 이유·출처·기준일을 AI가 설명하며, 표본·원문·금액 단위가 부족하면 순위를 보류한다. `S-07`·`S-08`의 AI Q&A와 `S-04`의 AI 주거비 해설은 선택 호출로만 제공한다. 상담 API는 제안 초안이며 확정된 24+4 계약 수에 넣지 않는다.
