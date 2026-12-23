# 로컬 시연 구성

이 문서는 독립 MySQL 8.4를 사용하는 로컬 통합 시연 구성을 설명한다. 서비스의 공유 배포 환경은 프런트엔드 Vercel, Spring Boot API Render, MySQL 호환 TiDB Cloud다. 로컬 통합 구성은 `http://localhost:3088`에서 별도로 실행한다. 기존 개발 서버3000/8080, 기존 MySQL3307 및 다른 프로젝트 컨테이너는 변경하지 않는다.

```bash
# 루트 .env에 지도/OAuth REST·브라우저 지도·공공데이터·GMS 키를 먼저 설정
scripts/local-rehearsal.sh up
scripts/local-rehearsal.sh status
# 기존 로컬 DB에서 이미 수집한 공개 자료만 새 시연 DB에 복사 (선택)
scripts/local-rehearsal.sh seed-public
curl --fail http://localhost:3088/healthz
scripts/local-rehearsal.sh logs
scripts/local-rehearsal.sh down
```

- 최초 실행은 root `.env`의 필요한 키만 `deploy/.env.local`에 복사하고, 별도 DB 암호/JWT 키를 생성한다. 값은 출력하지 않고 파일 권한600으로 저장한다. 이미 있으면 덮어쓰지 않는다. `.env.local`은 Git/Docker context에서 제외된다.
- `down` 뒤 다시 `up`해도 DB 볼륨은 유지된다. `down -v`는 데이터 삭제이므로 이 스크립트에 포함하지 않는다.
- prod profile·동일한 API 프록시로 실행하며 개발자 목 인증을 포함하지 않는다. 개발 목 사용자/집 카드로 화면을 볼 때는 기존 `npm --prefix fe run dev`와 개발 모드 도구를 사용한다.
- 실제 카카오 로그인은 앱 콘솔에 `http://localhost:3088/api/auth/kakao/callback`을 등록해야 한다. 등록하지 않은 상태를 로그인 성공이라고 표현하지 않는다. 로컬 전용 override만 Secure cookie=false이다.
- 수집 배치는 기본 비활성화다. 최초 실거래 수집은 설정한 지역/기간별 공공 API 권한과 한도를 확인한 뒤 한 인스턴스에서 `HOUSING_COLLECTION_ENABLED=true`로 활성화한다. 법령5개·판례2개 원문 근거는 Flyway로 적재되며, 빈 거래/정책 DB를 실데이터가 있는 것처럼 채우지 않는다.
- Nginx는 Docker DNS를 재조회해 백엔드 재생성 후 이전 IP를 계속 사용하지 않는다. FE는 backend readiness 이후 시작한다.
- `/healthz`는 API readiness(DB 포함), `/actuator/health/liveness`는 JVM 상태다. AI 공급자 실패는 전체 웹 readiness를 내리지 않는다. 운영 Swagger는 비활성화한다.
- 질문/응답에는 법적 확정 판단을 제공하지 않는다. HF403·공공 API429는 실제 상태로 표시하고 임의 금리·정책·판례로 대체하지 않는다.

## 재현 가능한 통합 점검

```bash
# 기본은 외부 AI 사용량 없이 계산·프로필·계약·대화 저장·소유권·탈퇴 점검
python3 scripts/integration-smoke.py
# 실제 GMS F1/F2/F4 호출과 판례 인용·비동기 분석까지 점검 (사용량 발생)
python3 scripts/integration-smoke.py --with-ai
```

검증 전용 두 사용자를 생성하고 같은 JWT 발급 규칙으로 서버 API/DB를 검사한다. 실제 카카오 OAuth 성공을 뜻하지 않는다. 생성한 집/계약은 논리 삭제하고, 계정 탈퇴와 대화 본문 삭제를 확인한다. 오류에도 fixture 계정을 정리하며 기존 사용자 데이터는 수정하지 않는다.

## 공유 배포 환경

현재 프런트엔드는 [Vercel](https://ssafy-youth-housing.vercel.app), API 서버는 [Render](https://ssafy-youth-housing-api.onrender.com), 운영 DB는 TiDB Cloud를 사용한다. `fe/vercel.json`이 `/api/*`를 Render로 전달한다. 배포 환경변수와 DB 자격 증명은 호스팅 설정에서 관리하고 저장소에는 기록하지 않는다. 신규 배포 및 롤백은 GitHub PR 검토와 각 호스팅의 배포 상태 확인 후 진행한다.

### 발표 전 Render 상태 확인

저장소 루트에서 `docker compose -f deploy/compose.monitor.yml up -d`로 실행한다. Alpine의 BusyBox crond가 매일 한국 시간 05:57에 한 번 예열하고 06:00부터 15:00까지 10분마다 Render의 `/actuator/health/readiness`에 요청한다. 일정 파일은 UTC 기준이다. `docker compose -f deploy/compose.monitor.yml logs -t`로 결과를 확인한다.

맥이 잠자거나 Docker가 멈추면 점검도 중단된다. [Render 무료 인스턴스](https://render.com/docs/free)는 15분간 요청이 없으면 절전 상태로 들어가며, 실행 시간은 무료 한도에 포함된다. 중지는 `docker compose -f deploy/compose.monitor.yml down`을 사용한다.

502가 계속되면 Render의 Events와 Logs에서 해당 시각의 재시작, 메모리 부족, DB 연결 오류를 확인한다. 상태가 정상으로 돌아온 뒤 서비스에서 카카오 로그인을 다시 시작한다. 인가 코드가 담긴 콜백 URL은 공유하지 않는다.

## 마이그레이션·복구

앱 시작 시 Flyway가 검증/적용한다. 공유 DB의 이미 적용된 파일은 수정하지 않는다. 배포 전 MySQL dump를 별도 저장소에 백업하고, 앱 롤백은 이전 이미지 태그를 사용한다. V404/V405는 새 테이블/인덱스·원문 추가이므로 이전 앱과 공존하지만, DB까지 되돌릴 때는 대화 백업 후 새 forward migration을 사용한다. 운영 데이터에서 검증하지 않은 무중단 롤백을 보장하지 않는다.

## 지도와 주소 검색

지도는 MapLibre·OpenFreeMap을 사용하며 초기화 실패 시 Leaflet·OpenStreetMap으로 전환합니다. 지도 JavaScript 키가 필요하지 않습니다.

서버 전용 `KAKAO_MAP_REST_API_KEY`로 주소와 아파트·오피스텔을 검색합니다. 아파트는 OpenStreetMap으로도 보완합니다. 카카오 주택 검색 시 `DATA_GO_KR_SERVICE_KEY`로 국토부 당월 전월세 신고 자료를 시군구·유형별로 조회해 캐시합니다. 배치와 별개로 캐시가 없으면 첫 조회 시 수집합니다.

대체 지도는 [OSM 타일 사용 정책](https://operations.osmfoundation.org/policies/tiles/)에 따라 HTTPS·출처 표시·브라우저 캐시·정상 Referer를 사용합니다. 사전 수집/다운로드/오프라인 저장은 하지 않습니다. 대규모 운영 시 전용 지도 공급자 사용을 검토하세요.
