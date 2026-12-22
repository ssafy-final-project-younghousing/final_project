# POI 연동 및 Feat1~4 회귀 검증

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-12-21 KST |
| 범위 | 로컬 개발3000/8080, 분리 시연3088, Feat1~4 |
| 상태 | 코드 구현·자동 검증 완료. 카카오 SDK 도메인/HF 권한/OAuth 실로그인은 외부 설정 미완료. SDK 실패 시 OSM 대체 지도 구현 |
| 근거 | 실제 API·DB·GMS 호출, 단위/통합 테스트, Chrome 데스크톱·393×852 모바일 에뮬레이션 |

## 2026-12-22 후속 검증

카카오 로그인 후 로컬 Docker에서 송파 헬리오시티를 검색해 가락동 913의 법정동 코드와 지번 좌표를 확인했습니다. MapLibre·OpenFreeMap에서 편의점 선택 후 마커가 중앙으로 이동했습니다. 5개 시설 범주는 카카오 Local 대체 응답으로 검증했고 Overpass 거리 정렬·반경 필터는 단위 테스트로 확인했습니다. 아래는 전환 전 기록입니다.

## 구현

F1 주변 시설은 input port→application→output port→카카오 Local 어댑터로 연결했습니다. `GET /api/places/nearby`는 반경/좌표/카테고리를 검증하고 최대15개 시설을 거리순 반환합니다. 지도 탐색·집 상세의 공통 LocationMap에 필터, 마커, 시설 목록, 거리(m), 원문 링크를 붙였습니다. 카카오 SDK가 실패하면 Leaflet1.9.4/OpenStreetMap 지도 공급자로 전환하고 같은 POI를 표시합니다. 양쪽 지도 로딩 실패 시 REST 시설 목록과 카카오맵 링크를 유지합니다. 주소/필터 변경과 이탈 시 이전 요청을 취소하며 실패/빈결과/재시도를 분리합니다. 동 중심 좌표는 개별 건물 위치와 구분하는 precision 필드를 추가했습니다.

모바일 탐색 중 발견한 홈 아이콘 선택/비선택 색상 반전을 수정했습니다. 기존 홈의 저장 주소·계약 금액·반환 내역은 변경하지 않았습니다.

## 실제 확인

- 카카오 Local 좌표 및 SW8/CS2/MT1/HP8/PM9 모두200. 신림역 기준 지하철4곳·편의점15곳·마트3곳·병원15곳·약국15곳, 거리 정렬·반경·출처 링크 검증. 수치는 검증 시점 검색 결과이며 고정 응답이 아닙니다.
- F1 실제 거래130건, 월세45만+관리비8만+1,500만×연4%÷12=580,000원, 금리6% 시 +25,000원. 계산 저장·이력 조회 검증.
- F2 실제 정책155건·모집공고113건 조회, 정책/공고 상세·공식 원문 링크 확인. 중위소득2026년 응답, 조건 비교 후 원본 프로필 불변, false 값 보존, 계정 분리 검증.
- F3 fixture 집→계약→입주 확인2종→반환4천만→미반환8백만 검증. 다른 소유자404, 없는/만료 토큰401 확인. 모바일 기존 계약 수정 폼에 저장값 표시 확인(기존 사용자 계약을 수정하지 않음).
- F4 실제 GMS 판례 질문 ANSWERED·인용·DB 대화 복원·멱등 재시도·본문 변경409·소유권 확인. 무관 질문은 모델 호출/가짜 근거 없이 NO_RELEVANT_EVIDENCE. 사실 수정 시 이전 대화 분리 확인.
- F1 GMS 분석 SUCCEEDED, F2 GMS 정책 Q&A SUCCEEDED/인용2건, F4 비동기 분석 COMPLETED와 모델 버전 저장 확인.
- 브라우저 모바일에서 저장 대화를 복원하고 “더 자세히 알려주세요” 후속 질문에 앞선 판례 맥락과 미반환액을 유지한 실제 GMS 응답 확인. 입력창은 하단, 보내기는 입력창 옆.
- 검증용 계정·집·계약만 정리. 탈퇴 후 대화 본문 제거와 토큰 무효 확인.

## 재현

```bash
./be/gradlew -p be test
npm --prefix fe test
npm --prefix fe run lint
npm --prefix fe run build
scripts/local-rehearsal.sh up
python3 scripts/integration-smoke.py --with-ai
```

자동 검증: BE284건, FE42건 통과. GMS 사용량이 발생하며 integration-smoke는 자신이 만든 fixture만 정리합니다. 브라우저 목 테스트와 실제 API 검증을 구분합니다.

## 외부 설정으로 남은 제한

1. 지도 JavaScript SDK는 현재 localhost:3000/127.0.0.1:3000/localhost:3088에401 `domain mismatched`. 카카오 앱 콘솔 웹 도메인 등록 필요. 카카오 지도 타일·마커의 실제 SDK 렌더링은 이 설정 전까지 미검증. Leaflet/OSM 대체 지도·동일 POI 오버레이·attribution·취소·정리는 실제 Leaflet을 사용하는 테스트로 확인했습니다. 브라우저 연결 복구 후 OSM 네트워크 타일·선택 위치·지하철 POI 마커·출처 표시를 데스크톱과393×852 모바일에서 실제로 확인했습니다. Vue 동적 클래스 갱신으로 SDK 클래스가 지워져 타일이 숨겨지는 문제를 발견해 표시 상태를 바깥 요소로 옮겼고 회귀 테스트를 추가했습니다. REST POI·좌표·외부 지도 링크는 정상.
2. HF 참고금리 공급자는403. 결과는UNAVAILABLE, 금리 직접 입력/계산 가능. 임의 금리로 성공 처리하지 않음.
3. 브라우저 검증은 기존 local 개발용 로그인 사용. API 통합 검증은 fixture용 유효 JWT 사용. 실제 카카오 OAuth 왕복 성공을 주장하지 않음.
4. 모바일은 에뮬레이션 확인이며 실기기 키보드·Safari 전체 동작 확인은 별도입니다.

OSM 타일은 현재 뷰포트만 조회하고 브라우저 캐시·정상 Referer·출처 표시를 유지합니다. 사전 수집·오프라인 기능은 제공하지 않습니다. 서비스 규모가 커지면 사용 정책에 맞는 공급자로 교체해야 합니다.

공급자 명세: [OSM Tile Usage Policy](https://operations.osmfoundation.org/policies/tiles/), [Leaflet](https://leafletjs.com/), [카카오 Local REST API](https://developers.kakao.com/docs/ko/local/dev-guide#search-by-category).
