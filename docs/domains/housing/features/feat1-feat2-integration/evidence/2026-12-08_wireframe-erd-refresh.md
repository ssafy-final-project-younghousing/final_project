# 와이어프레임·ERD 재생성 검증 (2026-12-08)

## 입력 근거

- 현재 `docs/domains/housing/features/feat1-feat2-integration/`의 `experience/screen-definition.md`, `experience/scenarios-and-wireframes.md`, `experience/screen-api-traceability.md`, `contracts/user-input-and-boundaries.md`, `contracts/mvp-erd.md`를 사용했다. `docs/_legacy/`와 과거 `docs/feat*/`는 입력에서 제외했다.
- 사용자 확인에 따라 사전 진입 `S-00A`·`S-00B`를 유지하고 화면 정의서에 명시했다. 핵심 구현 화면은 `S-01`~`S-08`의 8개다.

## 갱신 결과

- `prd-deck.json`의 S-02를 육각형 지도 동 핀·거래 정보 패널로 구성하고, 관심 주택 등록 폼은 클릭해서 여는 S-02A 드로어로 분리했다. 입력 필드는 사용자 입력 계약의 필수값과 관리비 확인 규칙을 따른다. 지도 좌표와 표시 가격은 **화면 설계용 예시**이며 실측값이나 실제 지도 타일이 아니다.
- 거래 비교, 월 지출·대출 입력, 지원 프로필, 정책·공고 목록과 상세 화면을 화면 정의서의 기능·상태에 맞췄다. 표본 부족, 원문 누락, 금액 단위 미검증은 화면 상태로 표시한다.
- 17테이블 ERD의 316개 컬럼에 DDL 기반 NULL 여부와 140개 PK/FK/UK/IX 배지를 채웠다. 20개 관계선은 기존 정본을 유지했다. `housing_notice.is_active`는 DDL에서 NULL 제약을 명시하지 않은 생성 컬럼이므로 비필수 표기로 남겼다.
- 홈에서 집 탐색과 정책·공고 추천으로 분기하고, User Flow를 별도 섹션에 표시했다. `prd.html`은 `prd-deck.json`에서 `render_prd_html.py --react`로 재생성했다.
- 후속 사용자 피드백에 따라 같은 경로를 반복하던 여정 흐름도·전후 타임라인을 현재 PRD에서 제거했다. 화면 이동 그래프에는 `S-01 → S-02`와 `S-01 → S-06`, `S-06 → S-07`과 `S-06 → S-08`을 각각 독립 분기선으로 표시한다. `S-04 → S-05 → S-06` 연결도 복구했다. 전후 비교 블록은 비교 근거가 있는 다른 보고서에서만 사용한다.
- 03장 화면 이동 그래프에는 실제 edge를 따라 이동하는 작은 원을 추가했다. 선은 정적 상태에서도 읽히고, 원은 6.4초 주기로 시작·끝에서 조금 빠르게 이동한다. 일시정지·모션 감소·화면 밖 정지를 제공한다. 모바일 와이어프레임의 가짜 노치와 시간·통신 상태바를 제거했다.
- 후속 클릭 점검에서 `groups[].id`(`integration`·`f1`·`f2`)와 `screens[].group`(`F1`·`F2`) 불일치 및 통합 그룹 빈 화면을 발견했다. 화면 소속을 다시 배정하고 그룹 코드를 정규화했다. 통합·F1·F2 필터, 화면 탭, 통합 홈에서 F1 화면으로 가는 CTA를 Chrome에서 클릭해 모두 목적지 화면이 열리는 것을 확인했다.
- 화면 이동 그래프에서 CSS 연결선과 JS 이동 원의 경로를 따로 계산해 시각적으로 어긋나는 문제를 확인했다. 실제 edge마다 하나의 SVG `path d`를 생성해 정적 선과 `<animateMotion>`이 공유하도록 바꾸고, JS 준비 후 CSS 폴백 선을 숨겼다. Chrome DOM에서 모든 정적 선 `d`와 이동 원 `path`가 같은지 확인했다.
- 사용자 선택에 따라 `S-09` 전역 주거 상담을 P2 선택 표본으로 추가했다. `S-04` 계산과 `S-07`·`S-08` 원문 상세는 AI 없이 완결하고, 우측 아래 버튼으로 상담을 열어 이전 화면으로 돌아가게 했다. 가중 비교와 새 API는 설계 제안으로만 두고 확정 8화면·24+4 계약 수에 합산하지 않았다.

## 검증

- `validate_feature_package.py`: PASS
- `validate_html_deck.py --browser`: PASS (Chrome 1920×1080, 유효 글자 크기 검사 포함)
- Chrome DOM 상호작용 점검: User Flow의 `S-02A` 카드 → 등록 드로어 탭, 홈의 정책 추천 CTA → `S-06` 탭 이동 모두 PASS
- `check_docs.py docs`: 오류 0, 경고 0 (`build_index.py` 실행 후)
- 렌더링 화면에서 S-02 지도·핀·정보 패널을 육안 확인했다. 실제 API 연동·DB 실행은 이 문서 검증 범위가 아니다.
