/label ~be

## 📌 작업 개요 (What & Why)
- 어떤 기능을 구현/수정했는지 한눈에 알 수 있도록 핵심을 요약합니다.

## 🛠 변경 상세 내역 (Detailed Changes)
- [ ] **기능 구현 내용**: 구체적으로 어떤 기능이 추가/수정되었는지 작성
- [ ] **API / DB 변경 사항**: 신규 엔드포인트 또는 테이블/컬럼/Flyway 마이그레이션 변경 내용 (없으면 N/A)
- [ ] **fe 연동 영향**: 엔드포인트/요청·응답 스키마가 바뀌었다면 `fe/` 쪽 PR 링크 또는 변경 내용 (없으면 N/A)

## 🧪 자체 검증 결과 (Verification)
- [ ] `./gradlew compileJava` / `compileTestJava` 통과
- [ ] `./gradlew test` 통과 (Docker 데몬 필요, Testcontainers) — 불가하면 사유 기재
- [ ] 기능 검증 증빙 (테스트 결과 로그, Postman/curl 응답 스니펫 등)

## 🔗 관련 문서 및 이슈 (Links)
- 관련 Issue: Closes # (이슈가 존재하는 경우에만 번호 기재, 없으면 생략)
- 관련 PRD/ERD 설계 문서: `docs/...`
- 관련 fe PR (연동 변경이 있는 경우): !

## 💬 리뷰어 참고사항 (Review Notes)
- 특별히 집중해서 검토해 주었으면 하는 코드 경로 또는 의사결정 사항이 있다면 작성합니다.
