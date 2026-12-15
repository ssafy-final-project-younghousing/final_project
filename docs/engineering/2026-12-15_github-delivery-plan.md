# 12월 22일 GitHub 구현 계획

| 항목 | 내용 |
|---|---|
| 상태 | review |
| 버전 | 1.0.0 |
| 갱신일 | 2026-12-15 |
| 근거 | origin/develop 9a4ed2d, 기능별 contracts, Figma 화면 |

API 계약은 12/16, 공통 UI·클라이언트는 12/17, 구현은 12/19, 통합은 12/21, 배포·시연은 12/22(KST)를 목표로 한다.

## 구현 순서

공통 계약 → 기능별 계약 → FE 공통 기반과 BE 구현 → FE 기능 연동 → 통합 검증 → 배포·시연. 기존 인증·계약·반환 코드는 재사용하고 계약과 회귀 검증에서 부족분을 확인한다.

## 작업 이슈

| 구분 | 이슈 |
|---|---|
| C0 | [[API/공통] 인증·응답·단위·오류·멱등 계약 확정](https://github.com/ssafy-final-project-younghousing/final_project/issues/4) |
| D0 | [[FE/공통] 디자인 토큰·공통 컴포넌트·상태 구축](https://github.com/ssafy-final-project-younghousing/final_project/issues/5) |
| F0 | [[FE/공통] Router·Pinia·API 클라이언트·인증 가드 구축](https://github.com/ssafy-final-project-younghousing/final_project/issues/6) |
| F1C | [[F1] API 계약 확정 · 지도·집 카드·시뮬레이션](https://github.com/ssafy-final-project-younghousing/final_project/issues/7) |
| F1-1 | [[F1] BE · 주소·건물·지도·실거래 수집과 조회](https://github.com/ssafy-final-project-younghousing/final_project/issues/8) |
| F1-2 | [[F1] BE · 집 카드·월 부담·시뮬레이션 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/9) |
| F1-3 | [[F1] FE · 지도·등록 드로어·거래 목록 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/10) |
| F1-4 | [[F1] FE · 월 부담·시뮬레이터·계산 이력 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/11) |
| F2C | [[F2] API 계약 확정 · 지원 프로필·정책·조건 비교](https://github.com/ssafy-final-project-younghousing/final_project/issues/12) |
| F2-1 | [[F2] BE · 정책·공고 수집·매칭·버전 관리](https://github.com/ssafy-final-project-younghousing/final_project/issues/13) |
| F2-2 | [[F2] BE · 임시 조건 비교·정책 Q&A 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/14) |
| F2-3 | [[F2] FE · 지원 조건·추천·상세·신청 준비 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/15) |
| F2-4 | [[F2] FE · 조건 전후 비교·Q&A·복귀 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/16) |
| F3C | [[F3] API 계약 대조 · 계약·계정·알림·상담 정보](https://github.com/ssafy-final-project-younghousing/final_project/issues/17) |
| F3-1 | [[F3] BE · 기구현 계약 검증·일정·계정 잔여 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/18) |
| F3-2 | [[F3] FE · 카카오 로그인·마이페이지·계정 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/19) |
| F3-3 | [[F3] FE · 계약 등록·상세·수정·갱신·입주·일정 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/20) |
| F4C | [[F4] API 계약 확정 · 반환·상담 상태·대화 확장](https://github.com/ssafy-final-project-younghousing/final_project/issues/21) |
| F4-1 | [[F4] BE · 반환 API 회귀·상담 상태·비동기 작업 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/22) |
| F4-2 | [[F4] BE · 법령·판례 RAG·인용·대화 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/23) |
| F4-3 | [[F4] FE · 반환 기록·상담 질문·결과·채팅 구현](https://github.com/ssafy-final-project-younghousing/final_project/issues/24) |
| E2E | [[통합] Feat1~4 웹·모바일 계약·E2E 검증](https://github.com/ssafy-final-project-younghousing/final_project/issues/25) |
| SHIP | [[운영] 배포·시드·12/22 시연 리허설](https://github.com/ssafy-final-project-younghousing/final_project/issues/26) |

## 운영 기준

- 이슈마다 FE/BE, Feature, 작업 성격, 우선순위 라벨과 선행 작업·수용 조건을 기록했다. 담당자 지정은 팀 분담에 따른다.
- API 계약에 입력·응답·원 단위 계산·오류·권한·페이지네이션·상태·출처를 포함한다. 시뮬레이터·조건 비교·상담 정보·자유 대화·지도 좌표/POI는 디자인과 현재 명세의 차이를 먼저 판단한다.
- 12/16 계약 검토에서 MVP 필수 범위와 확장 범위를 결정하고 후순위는 priority:P1로 조정한다. 현재 이슈는 요청 기능의 전체 후보 범위다.
- 기본 브랜치 master와 PR 대상 develop을 구분한다. develop 머지 및 수용 조건 확인 후 관련 이슈를 명시적으로 닫는다.
- 생성 시 열린 기존 이슈가 없어 종료한 이슈는 없다. 이미 머지된 PR #1, #3에 대해 사후 완료 이슈를 만들지 않았다.
- 이 계획은 작업 분해다. API 구현·실호출·전체 E2E 완료를 뜻하지 않는다.
