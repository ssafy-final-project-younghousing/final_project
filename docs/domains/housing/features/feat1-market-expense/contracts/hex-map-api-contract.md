# H3 공간 집계 지도 API 계약 (`GET /api/map/hex-clusters`)

> 상태: 활성 계약 (Code-First 정본 `/v3/api-docs`와 동기화)  
> 갱신일: 2026-12-23

## 1. 엔드포인트

- `GET /api/map/hex-clusters`
- 쿼리 파라미터:
  - `resolution` (`int`, 기본 `8`, 허용: `7 | 8`)
  - `cells` (`String`, 필수, 콤마 구분 H3 셀 ID 목록, 중복 제거 후 `1~120`개)
  - `propertyType` (`ALL | APARTMENT | OFFICETEL | MULTI_FAMILY | SINGLE_FAMILY`, 기본 `ALL`)
  - `leaseType` (`MONTHLY_RENT | JEONSE | ALL`, 기본 `MONTHLY_RENT`)
  - `months` (`int`, `1~24`, 기본 `12`)
  - `maxMonthlyBudgetManwon` (`Long`, 선택, `>= 0`)
- 헤더:
  - 요청 `If-None-Match` (선택) → 일치 시 `304 Not Modified`
  - 응답 `ETag` (`W/"hex-{aggregationVersion}-{dataVersion}-{hash}"`), `Cache-Control: max-age=30, private`

## 2. 집계 규칙 (`aggregationVersion`)

| `propertyType` | `aggregationVersion` | 거래 귀속 기준 |
|---|---|---|
| `APARTMENT` | `COMPLEX_V2` | 검증된 단지 대표점(`apartment_complex_coordinate`)의 H3 셀 (`h3_res7` / `h3_res8`) |
| `OFFICETEL`, `MULTI_FAMILY`, `SINGLE_FAMILY` | `DONG_V1` | 기존 법정동 중심점(`dong-center:*`)의 H3 셀 |
| `ALL` | `HYBRID_V2` | 아파트는 단지 대표점, 비아파트는 법정동 중심점 |

- 한 거래는 해상도마다 단 하나의 셀에만 귀속한다(여러 셀에 걸친 단지도 대표점 1개 사용).
- 지도 조회 요청 중 외부 좌표 API를 호출하지 않으며, DB에 영속 저장된 검증 좌표만 사용한다.
- 좌표 미매칭 아파트 거래는 셀 통계(`items`)에 섞지 않고 `unmatchedDongs`로 분리 반환한다.
- 보존 불변식: 조회 대상 법정동/단지 범위에서 `sum(items.txCount) + sum(unmatchedDongs.txCount) == 원본 거래 건수`.
- 중앙값(`medianDepositManwon`, `medianRentManwon`, `p25RentManwon`, `p75RentManwon`)은 셀에 귀속된 거래 원자료에서 직접 계산한다.

## 3. 응답 스키마 변경 사항 (하위 호환 추가 필드)

```json
{
  "data": {
    "resolution": 8,
    "propertyType": "APARTMENT",
    "leaseType": "MONTHLY_RENT",
    "months": 12,
    "maxMonthlyBudgetManwon": 60,
    "aggregationVersion": "COMPLEX_V2",
    "items": [
      {
        "hexId": "8830e36a05fffff",
        "resolution": 8,
        "centerLat": 36.3251234,
        "centerLng": 127.3914567,
        "txCount": 14,
        "medianDepositManwon": 3000,
        "medianRentManwon": 55,
        "p25RentManwon": 45,
        "p75RentManwon": 65,
        "wolseSummary": { "txCount": 14, "medianDepositManwon": 3000, "medianRentManwon": 55 },
        "jeonseSummary": { "txCount": 0, "medianDepositManwon": null, "medianRentManwon": null },
        "dongs": [{ "bjdCode": "3014011200", "sggCode": "30140", "umdName": "태평동", "txCount": 14 }],
        "sampleStatus": "NORMAL",
        "withinBudget": true
      }
    ],
    "unmatchedDongs": [
      {
        "bjdCode": "3014011200",
        "sggCode": "30140",
        "umdName": "태평동",
        "txCount": 2,
        "reason": "COORDINATE_UNMATCHED"
      }
    ],
    "diagnostics": {
      "requestedCells": 72,
      "l1HitCells": 0,
      "l2HitCells": 0,
      "computedCells": 12,
      "dbQueries": 3,
      "estimatedLegacyQueries": 864,
      "elapsedMs": 18,
      "cacheTier": "COLD_COMPUTED",
      "singleFlightShared": false,
      "dataVersion": "COMPLEX_V2:20261223000000",
      "etag": "W/\"hex-COMPLEX_V2-20261223000000-a1b2c3d4e5f6\""
    }
  }
}
```

## 4. 캐시 무효화 및 버전 분리

- L1(Caffeine), L2(`rent_hex_summary`), 브라우저 LRU, `ETag` 모두 `aggregationVersion`과 `dataVersion`을 키/검증에 포함한다.
- `rent_hex_summary`는 `aggregation_version` 컬럼을 포함해 구버전 동 집계(`DONG_V1`)가 단지 집계(`COMPLEX_V2`)로 노출되지 않도록 분리한다.
- 신규 거래 수집(`evictDistrict`) 및 단지 좌표 정정(`evictCoordinateChange`) 시 이전·새 셀의 모든 관련 해상도(7·8), 빈 결과(negative cache), `dataVersion`, `ETag`를 함께 무효화한다.
