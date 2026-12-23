# 지도 집계와 화면 조회 개선 결과 보고서

> 작성일: 2026-12-23  
> 기준 요청서: [map-improvement-brief.md](map-improvement-brief.md)  
> 주의: 운영 DB 변경·배포·커밋 없이 로컬 테스트·벤치마크 환경에서만 검증했으며, 미측정 항목은 `미측정`으로 명시했습니다.

---

## 1. 구현 범위

### 1.1 API 계약 및 DB 스키마
- **계약 문서 선반영**: [hex-map-api-contract.md](../docs/domains/housing/features/feat1-market-expense/contracts/hex-map-api-contract.md) 작성 및 `HexClustersResponse` Swagger 스키마에 `aggregationVersion`, `unmatchedDongs` 하위 호환 필드 추가.
- **Flyway 마이그레이션**: [V407__create_apartment_complex_coordinate_and_hex_version.sql](../be/src/main/resources/db/migration/V407__create_apartment_complex_coordinate_and_hex_version.sql)
  - `apartment_complex_coordinate` 테이블 신설 (`complex_key` PK, 정규화 주소, 검증 좌표 `lat`/`lng`, `h3_res7`/`h3_res8`, `source`, `status`, `retry_count`, `updated_at`, H3·시군구·갱신시점 인덱스).
  - `rent_hex_summary`에 `aggregation_version` 컬럼 및 복합 PK 추가(`DONG_V1`과 `COMPLEX_V2`/`HYBRID_V2` 완전 분리).

### 1.2 백엔드: 단지 대표점 집계·배치 지오코딩·캐시 무효화
- **단지 식별자 및 영속 배치**: [ApartmentComplexKey.java](../be/src/main/java/com/youthhousing/housing/adapter/out/persistence/ApartmentComplexKey.java), [ApartmentComplexCoordinateService.java](../be/src/main/java/com/youthhousing/housing/adapter/out/market/ApartmentComplexCoordinateService.java)
  - `sggCode:umdName:aptName:jibun` 정규화 키와 주소 질의로 중복 제거.
  - 재실행 가능(이미 `VERIFIED`인 단지는 외부 호출 0회로 건너뜀), 호출 상한(`maxExternalCalls`), 최소 호출 간격(`minIntervalMs`), 제한 재시도(`maxRetries`) 적용.
  - 지도 조회 경로(`/api/map/hex-clusters`)에서는 외부 좌표 API를 절대 호출하지 않고 DB 영속 좌표만 조회.
- **공간 집계 어댑터**: [HexSpatialMarketAdapter.java](../be/src/main/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialMarketAdapter.java)
  - `APARTMENT` → `COMPLEX_V2`(단지 대표점 H3 셀 귀속), `ALL` → `HYBRID_V2`(아파트 단지 대표점 + 비아파트 법정동 중심점), 비아파트 → `DONG_V1`(기존 동작 보존).
  - 한 거래는 해상도마다 단 하나의 셀에만 귀속하며, 좌표 미매칭 아파트 거래는 셀 통계(`items`)에 섞지 않고 `unmatchedDongs`로 분리 반환.
  - `evictCoordinateChange`로 좌표 등록·정정 시 이전·새 셀의 해상도 7·8 L2 요약, L1 캐시(빈 결과 포함), `dataVersion`, `ETag`를 함께 무효화.

### 1.3 프런트엔드: 교차 셀 계산·분할 요청·부분 실패 처리
- **공간 캐시·분할 유틸**: [hexSpatialCache.js](../fe/src/utils/hexSpatialCache.js)
  - `viewportToHexCells`: `polygonToCells` 중심점 판정 및 72개 절단 제거 → `h3-js` `polygonToCellsExperimental(..., POLYGON_TO_CELLS_FLAGS.containmentOverlapping)` 적용.
  - `cellIntersectsBounds`: 육각형 꼭짓점·사각형 꼭짓점·변 교차를 독립 판정하는 기하학 검증 함수 추가.
  - `chunkCells` + `fetchHexChunks`: 캐시 미스 셀만 중복 제거 후 72개 단위(API 상한 120 이하)로 분할, 동시 요청 상한(`concurrency=2`), `AbortSignal` 취소, 부분 실패 셀(`failedCells`) 분리.
  - `createHexSpatialCache`: 캐시 키에 `aggregationVersion` 포함, `loaded` / `empty` / `unqueried`(실패) 상태 구분.
- **지도 컴포넌트**: [LocationMap.vue](../fe/src/components/housing/LocationMap.vue)
  - 이동·확대 시 이전 요청 취소(`AbortController`) + 시퀀스 번호(`hexRequestSeq`)로 늦은 응답 차단, 성공 청크만 캐시·렌더링하고 실패 청크는 빈 결과로 캐시하지 않음.

---

## 2. 재현 명령

```bash
# 1) 백엔드 단위·회귀·아키텍처·벤치마크 테스트
cd be && ./gradlew test \
  --tests '*HexSpatialComplexAggregationTest' \
  --tests '*HexSpatialBenchmarkTest' \
  --tests '*Feature12ArchitectureTest' --info

# 2) 프런트엔드 린트·단위 테스트(뷰포트 기준선·분할·부분실패 포함)·프로덕션 빌드
cd fe && npm run lint && npm run test && npm run build
```

---

## 3. 전후 비교 표

### 3.1 거래 귀속 정확도 및 위치 회귀 표본 (백엔드)

| 항목 | 개선 전 (`DONG_V1`) | 개선 후 (`COMPLEX_V2` / `HYBRID_V2`) | 비고 / 검증 근거 |
|---|---|---|---|
| 태평동 중심점 `(36.32643, 127.39454)` H3 res 8 | `8830e36a01fffff` (셀 D) | `8830e36a01fffff` (셀 D, 비아파트 유지) | `HexSpatialComplexAggregationTest` |
| 삼부2차 대표점 `(36.3249977, 127.391213)` H3 res 8 | 셀 D로 오귀속 (법정동 중심점 묶음) | `8830e36a05fffff` (셀 C, 단지 대표점 귀속) | `HexSpatialComplexAggregationTest` |
| 아파트 거래 보존 불변식 (`표본 100건`) | 셀 합 100건 (미매칭 구분 없음) | 셀 합 `85건` + `unmatchedDongs` `15건` = `100건` | 누락 `0건`, 중복 `0건` |
| 좌표 매칭률 (테스트 표본 분모 `100건`) | 해당 없음 (동 중심점 일괄) | `85 / 100` (`85.0%`), 미매칭 `15건` 분리 | 실운영 전체 시군구 분모 매칭률: **미측정** |
| 구버전 `DONG_V1` 혼입 방지 | 버전 분리 없음 | `aggregation_version` PK·L1·ETag 분리 (`0건` 혼입) | Stale `DONG_V1` 시드 테스트 통과 |
| 지도 조회 중 외부 좌표 API 호출 | `0회` | `0회` (`verifyNoInteractions(geocoding)`) | 배치 사전 영속화 전용 |

### 3.2 화면 교차 셀 누락 및 분할 요청 (프런트엔드)
- 비교 기준: 북쪽 위(bearing `0`), 기울기 `0`, 중심 `36.3256, 127.3924`, MapLibre zoom `12.8`, CSS `957×618px`, H3 해상도 `8`

| 항목 | 개선 전 (`polygonToCells` + 72개 절단) | 개선 후 (`containmentOverlapping` + 분할) | 비고 |
|---|---|---|---|
| 중심점 포함 셀 수 | `88개` | `88개` (참고 기준) | `hex-spatial-cache.spec.js` 재현 |
| 실제 화면 교차 셀 수 | `112개` | `112개` | `cellIntersectsBounds` 독립 검증 |
| 클라이언트가 요청한 셀 수 | `72개` (절단) | `112개` (전수) | 중복 `0개` |
| 화면 교차 셀 누락 수 | **`40개` 누락** (`35.7%`) | **`0개` 누락** (`0.0%`) | 1-ring 인접 셀 전수 교차 검증 |
| 콜드 캐시 API 요청 횟수 (상한 72 기준) | `1회` (`72`) | `2회` (`72 + 40`, 동시성 제한 `2`) | 정확도 개선에 따른 추가 요청 `+1회` |
| 부분 실패 시 실패 셀 처리 | 전체 실패 처리 | 성공 청크 캐시·표시, 실패 셀 `unqueried` 유지 | 빈 결과(`empty`)와 구분 |

### 3.3 백엔드 성능·DB 쿼리·응답 크기 (콜드 / 웜 분리)
- 측정 환경: 로컬 JVM (`HexSpatialBenchmarkTest`, `HexSpatialComplexAggregationTest`, 인메모리 Mock Mapper 기준)

| 시나리오 | 반복 횟수 | DB 쿼리 수 | 응답 p50 | 응답 p95 | 응답 바이트 | 비고 |
|---|---|---|---|---|---|---|
| `COMPLEX_V2` 콜드 (아파트 100건, 2셀) | `30회` | `4회` | `1.698ms` | `2.801ms` | `1,541 B` | L2 조회(1) + H3/시군구 좌표 조회(2) + 거래 배치(1) |
| `COMPLEX_V2` 웜 L1 (동일 조건) | `30회` | `0회` | `0.032ms` | `0.039ms` | `1,541 B` | Caffeine L1 히트 |
| `HYBRID_V2` 20개 동·4유형·12개월 콜드 | `1회` | `4회` | `76.27ms` (단일) | 미측정 | 미측정 | 기존 `DONG_V1` 콜드(`2회`) 대비 **+2회 DB 쿼리** 추가 |
| `HYBRID_V2` L2 Read-Model 히트 | `1회` | `1회` | `4.45ms` (단일) | 미측정 | 미측정 | L1 비어 있을 때 DB 1회 |
| `HYBRID_V2` L1 웜 히트 | `1회` | `0회` | `0.26ms` (단일) | 미측정 | 미측정 | DB 0회 |
| 동시 100스레드 Single-Flight | `100동시` | L2 `1회` + 거래 `1회` | 전체 벽시계 `84.75ms` | 미측정 | 미측정 | `99/100` 팔로워 공유 |
| 실제 MySQL 네트워크 포함 E2E p50/p95 | — | — | **미측정** | **미측정** | **미측정** | 운영 DB 변경 금지·로컬 단위 벤치마크 범위 |

### 3.4 정확도 개선에 따른 추가 비용 공개
1. **백엔드 콜드 미스 DB 쿼리 증가**: 아파트 포함 조회(`APARTMENT`, `ALL`)의 콜드 미스 시 `apartment_complex_coordinate` 조회(H3 셀 기준 + 시군구 기준)로 **DB 쿼리가 기존 2회 → 4회(+2회)** 증가합니다. 단, L2 히트(`1회`)와 L1 웜 히트(`0회`)에서는 추가 DB 비용이 없습니다.
2. **프런트엔드 콜드 요청 분할 증가**: 기준 뷰포트(`957×618px`, zoom `12.8`, H3 `8`)에서 누락 40개 셀을 해소하기 위해 콜드 캐시 요청이 **1회(72셀) → 2회(72+40셀)**로 1회 증가하며, 브라우저 LRU 캐시 상한을 `300 → 600`으로 확장했습니다.

---

## 4. 근거 파일

- API 계약: [docs/domains/housing/features/feat1-market-expense/contracts/hex-map-api-contract.md](../docs/domains/housing/features/feat1-market-expense/contracts/hex-map-api-contract.md)
- DB 마이그레이션: [be/src/main/resources/db/migration/V407__create_apartment_complex_coordinate_and_hex_version.sql](../be/src/main/resources/db/migration/V407__create_apartment_complex_coordinate_and_hex_version.sql)
- 백엔드 구현:
  - [be/src/main/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialMarketAdapter.java](../be/src/main/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialMarketAdapter.java)
  - [be/src/main/java/com/youthhousing/housing/adapter/out/market/ApartmentComplexCoordinateService.java](../be/src/main/java/com/youthhousing/housing/adapter/out/market/ApartmentComplexCoordinateService.java)
  - [be/src/main/java/com/youthhousing/housing/adapter/out/persistence/ApartmentComplexKey.java](../be/src/main/java/com/youthhousing/housing/adapter/out/persistence/ApartmentComplexKey.java)
  - [be/src/main/java/com/youthhousing/housing/adapter/out/persistence/HousingMapper.java](../be/src/main/java/com/youthhousing/housing/adapter/out/persistence/HousingMapper.java)
  - [be/src/main/java/com/youthhousing/housing/adapter/in/web/market/dto/response/HexClustersResponse.java](../be/src/main/java/com/youthhousing/housing/adapter/in/web/market/dto/response/HexClustersResponse.java)
- 프런트엔드 구현:
  - [fe/src/utils/hexSpatialCache.js](../fe/src/utils/hexSpatialCache.js)
  - [fe/src/components/housing/LocationMap.vue](../fe/src/components/housing/LocationMap.vue)
- 테스트:
  - [be/src/test/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialComplexAggregationTest.java](../be/src/test/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialComplexAggregationTest.java)
  - [be/src/test/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialBenchmarkTest.java](../be/src/test/java/com/youthhousing/housing/adapter/out/persistence/HexSpatialBenchmarkTest.java)
  - [fe/src/tests/hex-spatial-cache.spec.js](../fe/src/tests/hex-spatial-cache.spec.js)

---

## 5. 한계 및 유의사항

- **실운영 DB 매칭률 및 네트워크 E2E 지연 미측정**: 운영 DB 변경·외부 API 대량 호출을 금지한 기준에 따라 실제 전국/시군구 실거래 전체에 대한 실좌표 매칭률과 실제 MySQL 네트워크 왕복 포함 p50/p95는 `미측정`입니다.
- **단지 경계와 대표점의 차이**: 한 단지가 여러 H3 셀에 걸치더라도 거래 중복 집계를 막기 위해 대표점 1개 셀에만 귀속합니다. 따라서 화면 가장자리에 단지 일부가 보이더라도 대표점이 화면 밖 셀에 있으면 해당 단지는 화면 밖 셀로 집계되며, 이는 단지 경계(폴리곤) 기반 검색과 구분됩니다.
- **비아파트 유형**: 오피스텔·연립다세대·단독다가구는 기존 법정동 중심점(`DONG_V1`) 집계를 유지합니다.

---

## 6. 발표용 두 문장

> 아파트 실거래를 법정동 중심점이 아닌 사전 영속화된 단지 대표점 H3 셀로 집계하고 미매칭 거래는 별도 동 통계로 분리해, 태평동·삼부2차 같은 인접 셀 오귀속과 거래 건수 누락을 구조적으로 제거했습니다.  
> 동시에 지도 화면 조회를 중심점 포함·72개 절단에서 경계 교차(`containmentOverlapping`) 전수 추출과 캐시 미스 분할 요청(`72+40`)으로 전환해, 기준 뷰포트의 40개 셀 누락을 0개로 줄이면서도 L1/L2/버전 분리 캐시로 웜 조회 DB 비용 0회를 유지했습니다.
