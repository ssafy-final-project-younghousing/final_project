# Implementation Waves · Feature 2 (`WAVE-1`, `WAVE-4` ~ `WAVE-7`)

| Wave | 목표 | 선행 | 소유 모듈 | 게이트 |
|---|---|---|---|---|
| `WAVE-1` | 마이홈 `15108420`·법정동 `15077871` 활용신청(`G-2`/`G-3`) + `.github/workflows/` CI · Flyway `V3`~`V6` | 없음 | `policy`, `ingest-core` | `G-2` 단위 확인, CI·DDL 통과 |
| `WAVE-4` | 선택 프로필(다중지역)·복지로 이종 XML 파서·자동규칙·전국(`region_sido IS NULL`) | `WAVE-1` | `profile`, `policy` | `15090532` 36건 쿼터(`api_call_count`) 보호 |
| `WAVE-5` | 마이홈 `active_snapshot_json` 격리·Outbox(`+5m` 회수)·Chroma(`RETIRE_INDEX`)·단조 CAS | `WAVE-4` | `notice`, `outbox-rag`, `ai-gateway` | 단조 CAS, Chroma 필터, `DEAD_LETTER` |
| `WAVE-6` | React `S-05`~`S-08` · F3 `HousingContext v1.1.0` · 장애 격리 회귀 | `WAVE-5` | Frontend, Integration | 8화면 E2E, Python 장애 격리 |
| `WAVE-7` | 관측성(`X-Request-Id`/Chroma 디스크 알람) · `EXPLAIN` 게이트 · Chroma/Flyway 런북 드릴 | `WAVE-6` | `common`, Infra | 쿼터 80%·`DEAD_LETTER` 알람, 드릴 통과 |
