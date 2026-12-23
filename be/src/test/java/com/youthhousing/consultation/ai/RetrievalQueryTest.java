package com.youthhousing.consultation.ai;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class RetrievalQueryTest {
    @Test
    void 생략된_후속질문은_직전_검증된_질문으로_검색맥락을_보충한다() {
        assertThat(RetrievalQuery.contextualQuestion("더 자세히 알려주세요!", "임차권등기명령은 무엇인가요?"))
            .contains("임차권등기명령", "더 자세히");
        assertThat(RetrievalQuery.contextualQuestion("그다음은요?", null)).isEqualTo("그다음은요?");
    }

    @Test
    void 대체검색어는_확장주제어를_앞에두고_조사와_불용어를_뺀다() {
        var keywords = RetrievalQuery.forQuestion("전입신고와 확정일자 안 받았는데 보증금 다 받을 수 있어?").keywords();
        assertThat(keywords).startsWith("전입신고", "주민등록", "인도", "대항력");
        assertThat(keywords).contains("확정일자", "보증금", "반환")
            .doesNotContain("전입신고와", "받았", "받을", "있어", "안", "다", "수");
        assertThat(keywords).hasSizeLessThanOrEqualTo(RetrievalQuery.MAX_KEYWORDS);
    }

    @Test
    void 조사는_남는말이_두글자이상일때만_뗀다() {
        assertThat(RetrievalQuery.stripParticle("서류를")).isEqualTo("서류");
        assertThat(RetrievalQuery.stripParticle("임차인에게")).isEqualTo("임차인");
        assertThat(RetrievalQuery.stripParticle("인도")).isEqualTo("인도");
        assertThat(RetrievalQuery.stripParticle("보증금")).isEqualTo("보증금");
    }

    @Test
    void 새주제나_임의문장은_과거검색맥락에_섞지않는다() {
        assertThat(RetrievalQuery.contextualQuestion("전입신고는 어디서 하나요?", "임차권등기명령"))
            .isEqualTo("전입신고는 어디서 하나요?");
        assertThat(RetrievalQuery.contextualQuestion("그럼 피자를 추천해줘", "임차권등기명령"))
            .isEqualTo("그럼 피자를 추천해줘");
    }
}
