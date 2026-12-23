# 오픈 지도·주소 검색 운영 계약

- 검색: `GET /api/addresses/search?query=...&size=...`. 카카오 Local에서 주소와 지번을 우선 확인한다. 상세 지번이 없으면 사용자가 검색을 실행했을 때만 Photon의 OSM 자료를 조회하며 연결 장애 시 Nominatim 검색으로 전환한다. 1초당 1회 이하 직렬 처리·10분 캐시·최대 200개 캐시로 제한한다. `OPENSTREET_SEARCH_URL`·`NOMINATIM_SEARCH_URL`로 검색 서버를 변경할 수 있다. [Nominatim 사용 정책](https://operations.osmfoundation.org/policies/nominatim/)에 따라 사용자 검색 버튼으로만 호출하며 자동완성·일괄 수집을 하지 않는다. 공개 서버는 소규모 사용자 검색용이며 대규모 사용 시 자체 호스팅/관리형 서비스로 전환한다.
- Photon은 오픈소스 엔진이며 공개 서버는 가용성과 국내 데이터 완전성을 보장하지 않는다. 운영 규모 증가 시 자체 호스팅이나 관리형 공급자로 변경한다. [Photon 문서](https://github.com/komoot/photon), [API 규격](https://github.com/komoot/photon/blob/master/docs/api-v1.md).
- OSM에는 국내 법정동 코드가 없으므로 검색된 지역의 법정동 코드만 기존 카카오 국내 주소 자료로 검증한다. 카카오 의존성이 완전히 제거된 것은 아니다. 행정 코드나 지번을 임의 생성하지 않으며 검증할 수 없는 결과는 저장 후보에서 제외한다.
- OSM 도로/단지 후보는 `isDetailedParcel=false`, 정확한 지번은 미확정이다. 선택 좌표의 `source=OPENSTREETMAP`, `precision=STREET_OR_PLACE`. 건축물대장용 지번으로 단지 중심을 사용하지 않는다. 좌표는 DB 캐시에 저장하여 서버 재시작 후에도 조회한다.
- 주변 조회: `GET /api/places/nearby?latitude=...&longitude=...&category=APT&radius=1000`. 카카오 Local에서 아파트(`APT`, 1km)·오피스텔(`OFFICETEL`, 2km)을 검색한다. 아파트 조회가 실패하거나 결과가 없으면 Photon·Overpass를 사용한다. 주택은 거리순 검색과 정확도순 검색을 합쳐 중복을 제거한 뒤 최대 30곳을 거리순으로 표시한다. 당월 국토부 전월세 자료는 시군구·유형별 월 캐시를 재사용하며 법정동과 지번이 일치하는 최근 신고가만 표시한다. 실시간 매물 가격이 아니다.
- 지도: MapLibre/OpenFreeMap, 불가 시 Leaflet/OSM. 지도 이동 후 중심이 달라지면 주변 시설을 다시 조회한다.
- 입력: 1단계에서 주택·전월세를 필터링하고 단지 지번을 확인한다. 2단계에서는 선택한 신고 거래와 실제 계약 조건이 일치하는지 확인한다.
