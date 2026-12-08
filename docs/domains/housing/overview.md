# `housing` Domain Overview

## 핵심 도메인 책임
- 대학생·사회초년생이 관심 주택의 실거래 시세와 건축물대장 정보를 대조하고, 월세·관리비·대출금·금리를 반영한 월 지출과 AI 주거비 분석을 확인한 뒤, 복지로·마이홈 주거지원 정책·공고와 AI 원문 인용 Q&A를 탐색하는 `housing` 도메인이다.
- 전사 시스템 아키텍처·보안·관측성 정본은 [`system-architecture.md`](../../architecture/system-architecture.md), [`security-reliability-testing.md`](../../engineering/security-reliability-testing.md), [`observability-and-deployment.md`](../../infrastructure/observability-and-deployment.md)에 정의한다.

## 기능 패키지 (`features/`)
- [`feat1-market-expense`](./features/feat1-market-expense/README.md): Feature 1 · 주변 거래 비교 · 건물 정보 · 월 지출 및 AI 분석
- [`feat2-housing-support`](./features/feat2-housing-support/README.md): Feature 2 · 선택 프로필 · 복지로/마이홈 3상태 매칭 · Outbox RAG · AI Q&A
- [`feat1-feat2-integration`](./features/feat1-feat2-integration/README.md): Feature 1·2 통합 PRD 정본 · 17테이블 DDL · 24+4 API · 8화면 · 14기능 42장면
