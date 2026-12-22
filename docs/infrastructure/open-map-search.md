# 오픈 지도·주소 검색 운영 계약

- 검색: `GET /api/addresses/search?query=...&size=...`. 사용자가 검색을 실행했을 때만 Photon의 OSM 자료를 조회한다. 1초당 1회 이하 직렬 처리·10분 캐시·최대 200개 캐시로 제한한다. `OPENSTREET_SEARCH_URL`로 검색 서버를 변경할 수 있다.
- Photon은 오픈소스 엔진이며 공개 서버는 가용성과 국내 데이터 완전성을 보장하지 않는다. 운영 규모 증가 시 자체 호스팅이나 관리형 공급자로 변경한다. [Photon 문서](https://github.com/komoot/photon), [API 규격](https://github.com/komoot/photon/blob/master/docs/api-v1.md).
- OSM에는 국내 법정동 코드가 없으므로 검색된 지역의 법정동 코드만 기존 카카오 국내 주소 자료로 검증한다. 카카오 의존성이 완전히 제거된 것은 아니다. 행정 코드나 지번을 임의 생성하지 않으며 검증할 수 없는 결과는 저장 후보에서 제외한다.
- 도로/단지 후보는 `isDetailedParcel=false`, 정확한 지번은 미확정이다. 선택 좌표의 `source=OPENSTREETMAP`, `precision=STREET_OR_PLACE`. 건축물대장용 지번으로 단지 중심을 사용하지 않는다. 좌표는 DB 캐시에 저장하여 서버 재시작 후에도 조회한다.
- 주변 조회: `GET /api/places/nearby?latitude=...&longitude=...&category=APT&radius=1000`. 새 `APT` 카테고리는 Photon reverse의 OSM `landuse=residential`·`building=apartments` 검색으로 주거 단지 POI를 조회한다. 공급자 결과를 거리로 재검증하고 최대 15개·거리순·OSM 출처 링크로 표시한다. 실시간 매물이나 세대별 위치를 의미하지 않는다.
- 지도: MapLibre/OpenFreeMap, 불가 시 Leaflet/OSM. 출처를 유지한다. 초기 검색 전 지도 미리보기를 실제 선택 위치로 표시하지 않는다.
- 입력: 1단계 검색·주소 확인, 수동 입력은 접힌 보조 기능. 유형·계약 형태는 2단계에서만 입력한다. 아파트 POI 선택 시 해당 단지명 검색 결과에서 주소를 선택한다.
