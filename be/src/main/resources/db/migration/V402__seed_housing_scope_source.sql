-- Feature 4 · 상담 근거 자료 추가 (source_chunk)
-- 주택임대차보호법 제2조(적용 범위). 위반건축물·주거용이 아닌 건물(근린생활시설·사무실 등) 상담의 근거로 쓴다.
-- 현행(법률 제21065호, 시행 2026. 1. 2.) 본문을 2026-12-18 casenote.kr에서 글자 단위로 대조했다. content는 수정 금지(인용 검증, DEC-32).
-- 제3조의2(보증금의 회수) 제2항은 원문 전체를 글자 단위로 확인하지 못해 이번에도 넣지 않았다.

INSERT INTO source_chunk (source_type, title, source_version, locator, source_url, content, created_at) VALUES
('LAW', '주택임대차보호법 제2조(적용 범위)', '2026-01-02', '제2조',
 'https://www.law.go.kr/법령/주택임대차보호법/제2조',
 '이 법은 주거용 건물(이하 "주택"이라 한다)의 전부 또는 일부의 임대차에 관하여 적용한다. 그 임차주택(賃借住宅)의 일부가 주거 외의 목적으로 사용되는 경우에도 또한 같다.',
 UTC_TIMESTAMP(6));
