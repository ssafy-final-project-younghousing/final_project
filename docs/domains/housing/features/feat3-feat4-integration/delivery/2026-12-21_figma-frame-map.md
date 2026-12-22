# Feat3·4 Figma 프레임별 코드 지도

71개 웹·모바일 프레임을 디자인 컨텍스트와 프로토타입 상호작용으로 대조했다. 중복 프레임은 같은 실제 라우트의 API 상태로 구현하며 71개 정적 페이지로 복제하지 않는다. 경로 예시는 로컬 개발 사용자 1의 데이터다. 프레임 열람·코드 매핑과 모든 상태의 실기기 시각 검수는 다른 검증이다. 검증 결과는 [통합 기록](./2026-12-21_figma-screen-integration.md)을 참고한다.

| Figma 프레임 | 실제 경로 | 표시 조건·행동 |
|---|---|---|
| [W / P-02 저장한 집 선택](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14581) | `/profile/homes` | 선택·수정·삭제·등록 연결 |
| [M / P-02 저장한 집 선택](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14621) | `/profile/homes` | 선택·수정·삭제·등록 연결 |
| [W / P-01 내 프로필](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14662) | `/profile` | 계정·선택 집·계약·상담 정보 |
| [M / P-01 내 프로필](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14727) | `/profile` | 계정·선택 집·계약·상담 정보 |
| [W / P-04 회원탈퇴 확인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14793) | `/profile/withdraw` | 동의·탈퇴 오류 |
| [M / P-04 회원탈퇴 확인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14811) | `/profile/withdraw` | 동의·탈퇴 오류 |
| [W / P-03 로그아웃 확인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14830) | `/profile/logout` | 취소·로그아웃 |
| [M / P-03 로그아웃 확인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14845) | `/profile/logout` | 취소·로그아웃 |
| [W / P-05 내 정보 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14861) | `/profile/edit` | 닉네임 검증·저장 |
| [M / P-05 내 정보 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14885) | `/profile/edit` | 닉네임 검증·저장 |
| [W / A-01 카카오 로그인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14910) | `/login` | 로그인·취소/설정 오류 |
| [M / A-01 카카오 로그인](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14919) | `/login` | 로그인·취소/설정 오류 |
| [W  /  B-01  집 카드](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14929) | `/homes/6/leases` | 집별 계약·등록 연결 |
| [W  /  B-03 · 갱신  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14956) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [W  /  B-03 · 등록 직후  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14960) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [W  /  B-03 · 입주 확인  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14964) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [W  /  B-04  입주 체크](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14968) | `/leases/1/checks` | 읽기·날짜 수정 |
| [W  /  B-05  계약 갱신](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-14992) | `/leases/1/renew` | 새 조건·전후 비교·이력 |
| [W  /  B-06  계약 삭제](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15027) | `/leases/1/delete` | 대상 확인·동의 후 삭제 |
| [W  /  B-11  계약 조건 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15046) | `/leases/1/edit` | 실제 조건 수정·409 복구 |
| [M  /  B-01  집 카드](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15055) | `/homes/6/leases` | 집별 계약·등록 연결 |
| [M  /  B-03 · 갱신  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15074) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [M  /  B-03 · 등록 직후  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15080) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [M  /  B-03 · 입주 확인  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15086) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [M  /  B-04  입주 체크](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15092) | `/leases/1/checks` | 읽기·날짜 수정 |
| [M  /  B-05  계약 갱신](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15118) | `/leases/1/renew` | 새 조건·전후 비교·이력 |
| [M  /  B-06  계약 삭제](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15153) | `/leases/1/delete` | 대상 확인·동의 후 삭제 |
| [W / B-02 계약 등록](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15172) | `/leases/new?homeCardId=6` | 서버 집 금액 자동 채움 |
| [M / B-02 계약 등록](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15181) | `/leases/new?homeCardId=6` | 서버 집 금액 자동 채움 |
| [W  /  B-12  내 계약](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15193) | `/leases` | 정렬 목록·집 선택 |
| [W  /  B-03  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15279) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [W  /  B-12  계약 없음](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15283) | `/leases` | items=[] 빈 상태 |
| [W  /  B-11  계약 조건 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15291) | `/leases/1/edit` | 실제 조건 수정·409 복구 |
| [M  /  B-12  내 계약](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15300) | `/leases` | 정렬 목록·집 선택 |
| [M  /  B-03  계약 상세](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15385) | `/leases/1` | 등록·입주·갱신은 서버 데이터로 분기 |
| [M  /  B-12  계약 없음](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15391) | `/leases` | items=[] 빈 상태 |
| [M  /  B-11  계약 조건 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15400) | `/leases/1/edit` | 실제 조건 수정·409 복구 |
| [W / B-04A 입주 체크 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15437) | `/leases/1/checks/edit` | 변경 날짜 저장·서류 확인 |
| [M / B-04A 입주 체크 수정](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15459) | `/leases/1/checks/edit` | 변경 날짜 저장·서류 확인 |
| [W / 상태 / conflict · 계약 정보가 먼저 변경됐어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15481) | `/leases/1/edit` | 409: 사용자 수정 유지·최신 재조회 |
| [M / 상태 / conflict · 계약 정보가 먼저 변경됐어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15498) | `/leases/1/edit` | 409: 사용자 수정 유지·최신 재조회 |
| [W / 상태 / noAccess · 계약을 확인할 수 없어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15515) | `/leases/99999999` | 실제404 |
| [M / 상태 / noAccess · 계약을 확인할 수 없어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15524) | `/leases/99999999` | 실제404 |
| [W / discardLease · 수정한 내용을 저장하지 않을까요?](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15533) | `/leases/1/edit` | dirty 이탈 dialog |
| [M / discardLease · 수정한 내용을 저장하지 않을까요?](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15542) | `/leases/1/edit` | dirty 이탈 dialog |
| [W / P-06 저장한 상담 정보](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15552) | `/leases/1/consultation-info` | 최근 상담 조회·revision 수정 |
| [M / P-06 저장한 상담 정보](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-15598) | `/leases/1/consultation-info` | 최근 상담 조회·revision 수정 |
| [W / P-06 보증금 반환 상담 진입](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17669) | `/refunds` | 계약 선택·상담 진입 |
| [M / P-06 보증금 반환 상담 진입](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17690) | `/refunds` | 계약 선택·상담 진입 |
| [W  /  B-07  반환 기록](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17713) | `/leases/1/refunds/new` | 실제 입금·초과 검증 |
| [M  /  B-07  반환 기록](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17738) | `/leases/1/refunds/new` | 실제 입금·초과 검증 |
| [W / 상태 / refundSaved · 반환 기록을 저장했어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17765) | `/leases/1/refunds/new` | 실제 입금·초과 검증 |
| [M / 상태 / refundSaved · 반환 기록을 저장했어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17785) | `/leases/1/refunds/new` | 실제 입금·초과 검증 |
| [W  /  B-08  상담 시작](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17806) | `/leases/1/consultations/new` | 계약·체크 재사용 |
| [M  /  B-08  상담 시작](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17852) | `/leases/1/consultations/new` | 계약·체크 재사용 |
| [W  /  B-09  추가 질문](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17899) | `/consultations/1` | NEEDS_INFO question |
| [M  /  B-09  추가 질문](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17924) | `/consultations/1` | NEEDS_INFO question |
| [W / 상태 / unknown · 모르는 정보는 확인할 수 있게 도와드려요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17951) | `/consultations/1` | 모름 확인 후 답변 |
| [M / 상태 / unknown · 모르는 정보는 확인할 수 있게 도와드려요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17968) | `/consultations/1` | 모름 확인 후 답변 |
| [W  /  B-10  상담 결과](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-17986) | `/consultations/1` | NEEDS_MORE_INFO 포함 실제 판단 |
| [M  /  B-10  상담 결과](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18024) | `/consultations/1` | NEEDS_MORE_INFO 포함 실제 판단 |
| [W / 상태 / pending · 계약과 근거를 함께 확인하고 있어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18063) | `/consultations/1` | ANALYZING 폴링 |
| [M / 상태 / pending · 계약과 근거를 함께 확인하고 있어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18083) | `/consultations/1` | ANALYZING 폴링 |
| [W / 상태 / retry · 상담을 마치지 못했어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18103) | `/consultations/1` | FAILED 재분석 |
| [M / 상태 / retry · 상담을 마치지 못했어요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18120) | `/consultations/1` | FAILED 재분석 |
| [W / 상태 / claim · 청구 가능 여부를 근거와 함께 확인해요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18137) | `/consultations/1` | CLAIMABLE 결과 |
| [M / 상태 / claim · 청구 가능 여부를 근거와 함께 확인해요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18166) | `/consultations/1` | CLAIMABLE 결과 |
| [W / 상태 / difficult · 청구가 어려운 조건을 확인해요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18195) | `/consultations/1` | DIFFICULT 결과 |
| [M / 상태 / difficult · 청구가 어려운 조건을 확인해요](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18224) | `/consultations/1` | DIFFICULT 결과 |
| [W / B-11 대화로 이어서 상담](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18253) | `/consultations/1/chat` | 실제 후속 질문·모바일 composer |
| [M / B-11 대화로 이어서 상담](https://www.figma.com/design/1pcDprIWMVo2yaL4pLWugt?node-id=219-18295) | `/consultations/1/chat` | 실제 후속 질문·모바일 composer |
