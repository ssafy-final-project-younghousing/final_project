package com.youthhousing.consultation.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.youthhousing.MySqlTestcontainersConfiguration;
import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FailureCode;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.SourceType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 MySQL 8.4(Testcontainers)에 V400·V401을 적용하고 상담 SQL을 검증한다. Docker가 실행 중이어야 한다. 각 테스트는 롤백된다.
 * 분석기는 규칙 기반으로 둔다 (이 테스트는 Ollama가 필요 없다).
 */
@SpringBootTest
@Import(MySqlTestcontainersConfiguration.class)
@TestPropertySource(properties = "consultation.analyzer=rule-based")
@Transactional
class ConsultationMapperIntegrationTest {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 17, 3, 0, 0, 123_456_000);

    @Autowired
    ConsultationMapper mapper;

    @Autowired
    JdbcTemplate jdbc;

    long leaseId;
    long leaseVersionId;

    @BeforeEach
    void lease() {
        jdbc.update("INSERT INTO lease (home_id, revision, created_at, updated_at) VALUES (1, 0, ?, ?)", T0, T0);
        leaseId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO lease_version (lease_id, version_no, deposit, monthly_rent, start_date, end_date, created_at, updated_at) "
                + "VALUES (?, 1, 48000000, 0, ?, ?, ?, ?)", leaseId, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), T0, T0);
        leaseVersionId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    long insertCase(ConsultationStatus status, LocalDateTime at) {
        ConsultationCaseRow row = new ConsultationCaseRow(null, leaseId, status, 0,
                "{\"MOVE_OUT_DATE\": {\"state\": \"KNOWN\", \"value\": \"2026-12-31\"}}", null, at, at);
        mapper.insertCase(row);
        return row.getCaseId();
    }

    long insertAnalysis(long caseId, String judgement, LocalDateTime at) {
        AiAnalysisRow row = new AiAnalysisRow(null, caseId, leaseVersionId, 0, "{}",
                "{\"judgement\": \"" + judgement + "\"}", "test", at);
        mapper.insertAnalysis(row);
        return row.getAnalysisId();
    }

    @Autowired
    ChatExchangeMapper chats;

    @Test
    void 검증한_판례의_사건번호와_선고일과_원문링크를_검색한다() {
        var sources = mapper.searchSourceChunks("2005다4529 임차권등기 말소", "", 20);
        assertThat(sources).anySatisfy(row -> {
            assertThat(row.getSourceType()).isEqualTo(SourceType.PRECEDENT);
            assertThat(row.getLocator()).contains("2005다4529");
            assertThat(row.getSourceVersion()).isEqualTo("2005-06-09");
            assertThat(row.getSourceUrl()).isEqualTo("https://www.law.go.kr/LSW/precInfoP.do?precSeq=193797");
            assertThat(row.getContent()).contains("먼저 이행되어야");
        });
    }

    @Test
    void 질문에_따라_관련_근거를_검색한다() {
        var move = mapper.searchSourceChunks("임차권등기명령 등기 반환", "임차권등기명령", 3);
        assertThat(move).isNotEmpty();
        assertThat(move.getFirst().getTitle()).contains("임차권등기명령");
        var entry = mapper.searchSourceChunks("전입신고 주민등록 인도 대항력", "대항력", 3);
        assertThat(entry).isNotEmpty();
        assertThat(entry.getFirst().getContent()).contains("주민등록");
        assertThat(mapper.searchSourceChunks("쿼카 우주여행 피자", "", 3)).isEmpty();
    }

    @Test
    void 대체검색은_부분일치_점수와_주제어로_순위를_매긴다() {
        var entry = mapper.searchSourceChunksByKeywords(List.of("전입신고", "주민등록", "대항력"), "대항력", 3);
        assertThat(entry).isNotEmpty();
        assertThat(entry.getFirst().getTitle()).contains("대항력");
        var registry = mapper.searchSourceChunksByKeywords(List.of("임차권등기명령", "보증금", "반환"), "임차권등기명령", 3);
        assertThat(registry.getFirst().getTitle()).contains("임차권등기명령");
        assertThat(mapper.searchSourceChunksByKeywords(List.of("쿼카", "우주여행", "피자"), "", 3)).isEmpty();
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void 늦게등록한_관련원문도_ID제한없이_찾는다() {
        String title = "검색회귀전용" + java.util.UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO source_chunk(source_type,title,source_version,locator,source_url,content,created_at) "
                + "VALUES ('GUIDE',?,'test','test','https://example.invalid','산호초고양이검색검증',?)", title, T0);
            var result = mapper.searchSourceChunks("산호초고양이검색검증", "", 1);
            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getTitle()).isEqualTo(title);
        } finally {
            jdbc.update("DELETE FROM source_chunk WHERE title=?", title);
        }
    }

    @Test
    void 대화는_계정과_사례와_사실버전으로_분리하고_커서로_조회한다() {
        long caseId = insertCase(ConsultationStatus.NEEDS_INFO, T0);
        String context = "a".repeat(64);
        var first = new ChatExchangeRow(null, 101L, caseId, context, "request-1", "첫 질문", "첫 답변", "[]", "test", "ANSWERED", T0);
        var second = new ChatExchangeRow(null, 101L, caseId, context, "request-2", "다음 질문", "다음 답변", "[]", "test", "ANSWERED", T0);
        chats.insert(first);
        chats.insert(second);
        assertThat(chats.findPage(101, caseId, context, null, 1)).extracting(ChatExchangeRow::getExchangeId)
            .containsExactly(second.getExchangeId());
        assertThat(chats.findPage(101, caseId, context, second.getExchangeId(), 20)).extracting(ChatExchangeRow::getExchangeId)
            .containsExactly(first.getExchangeId());
        assertThat(chats.findPage(102, caseId, context, null, 20)).isEmpty();
        assertThat(chats.findPage(101, caseId, "b".repeat(64), null, 20)).isEmpty();
        assertThat(chats.findRequest(101, caseId, "request-1").getQuestion()).isEqualTo("첫 질문");
        assertThat(chats.findRequest(102, caseId, "request-1")).isNull();
        assertThat(chats.deleteByUser(101)).isEqualTo(2);
        assertThat(chats.findPage(101, caseId, context, null, 20)).isEmpty();
    }

    @Test
    void 사건을_저장하고_JSON과_마이크로초_시각을_그대로_읽는다() {
        long caseId = insertCase(ConsultationStatus.NEEDS_INFO, T0);

        ConsultationCaseRow row = mapper.findCase(caseId).orElseThrow();

        assertThat(row.getStatus()).isEqualTo(ConsultationStatus.NEEDS_INFO);
        assertThat(row.getFacts()).contains("MOVE_OUT_DATE");
        assertThat(row.getUpdatedAt()).isEqualTo(T0);  // 분석 결과 저장 조건(updated_at = startedAt)에 쓰인다
    }

    @Test
    void 답변은_revision이_맞을_때만_반영된다() {
        long caseId = insertCase(ConsultationStatus.NEEDS_INFO, T0);

        assertThat(mapper.updateAnswer(caseId, "{}", ConsultationStatus.ANALYZING, 1, T0)).isZero();
        assertThat(mapper.updateAnswer(caseId, "{}", ConsultationStatus.ANALYZING, 0, T0)).isEqualTo(1);
        assertThat(mapper.findCase(caseId).orElseThrow())
                .extracting(ConsultationCaseRow::getRevision, ConsultationCaseRow::getStatus)
                .containsExactly(1, ConsultationStatus.ANALYZING);
    }

    @Test
    void 분석_완료는_ANALYZING이고_시작_시각이_같을_때만_된다() {
        long caseId = insertCase(ConsultationStatus.ANALYZING, T0);
        LocalDateTime later = T0.plusSeconds(30);

        assertThat(mapper.completeAnalysis(caseId, T0.minusSeconds(1), later)).isZero();   // 이전 실행
        assertThat(mapper.completeAnalysis(caseId, T0, later)).isEqualTo(1);
        assertThat(mapper.failAnalysis(caseId, T0, FailureCode.AI_UNAVAILABLE, later)).isZero();  // 이미 COMPLETED
    }

    @Test
    void 재분석은_끝났거나_실패한_사건만_ANALYZING으로_바꾸고_실패_사유를_지운다() {
        long analyzing = insertCase(ConsultationStatus.ANALYZING, T0);
        long failed = insertCase(ConsultationStatus.ANALYZING, T0);
        mapper.failAnalysis(failed, T0, FailureCode.AI_TIMEOUT, T0.plusSeconds(1));

        assertThat(mapper.startAnalysis(analyzing, T0.plusSeconds(2))).isZero();
        assertThat(mapper.startAnalysis(failed, T0.plusSeconds(2))).isEqualTo(1);
        assertThat(mapper.findCase(failed).orElseThrow())
                .extracting(ConsultationCaseRow::getStatus, ConsultationCaseRow::getFailureCode)
                .containsExactly(ConsultationStatus.ANALYZING, null);
    }

    @Test
    void 오래된_ANALYZING만_AI_TIMEOUT으로_정리한다() {
        long stale = insertCase(ConsultationStatus.ANALYZING, T0.minusMinutes(10));
        long fresh = insertCase(ConsultationStatus.ANALYZING, T0.minusMinutes(1));

        mapper.failStaleAnalyses(T0.minusMinutes(5), T0);

        assertThat(mapper.findCase(stale).orElseThrow().getFailureCode()).isEqualTo(FailureCode.AI_TIMEOUT);
        assertThat(mapper.findCase(fresh).orElseThrow().getStatus()).isEqualTo(ConsultationStatus.ANALYZING);
    }

    @Test
    void 목록은_최신순이고_최신_분석의_판단을_JSON에서_꺼낸다() {
        long first = insertCase(ConsultationStatus.COMPLETED, T0);
        long second = insertCase(ConsultationStatus.NEEDS_INFO, T0.plusMinutes(1));
        insertAnalysis(first, "DIFFICULT", T0);
        insertAnalysis(first, "CLAIMABLE", T0.plusSeconds(10));

        assertThat(mapper.findSummariesByLease(leaseId))
                .extracting(ConsultationSummaryRow::getCaseId, ConsultationSummaryRow::getJudgement)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(second, null),
                        org.assertj.core.groups.Tuple.tuple(first, Judgement.CLAIMABLE));
    }

    @Test
    void 인용은_근거_원문과_조인해_읽고_시드된_법령이_있다() {
        long caseId = insertCase(ConsultationStatus.COMPLETED, T0);
        long analysisId = insertAnalysis(caseId, "CLAIMABLE", T0);
        SourceChunkRow article = mapper.findSourceChunks(20).stream()
                .filter(s -> "제4조 제2항".equals(s.getLocator())).findFirst().orElseThrow();

        mapper.insertCitation(analysisId, article.getChunkId(), "임대차관계가 존속되는 것으로 본다");

        assertThat(mapper.findLatestAnalysis(caseId).orElseThrow().getAnalysisId()).isEqualTo(analysisId);
        assertThat(mapper.findCitations(analysisId)).singleElement()
                .satisfies(c -> {
                    assertThat(c.getSourceType()).isEqualTo(SourceType.LAW);
                    assertThat(c.getSourceVersion()).isEqualTo("2026-01-02");
                    assertThat(c.getQuotedText()).isEqualTo("임대차관계가 존속되는 것으로 본다");
                });
    }
}
