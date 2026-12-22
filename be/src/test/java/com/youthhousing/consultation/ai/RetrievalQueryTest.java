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
    void 새주제나_임의문장은_과거검색맥락에_섞지않는다() {
        assertThat(RetrievalQuery.contextualQuestion("전입신고는 어디서 하나요?", "임차권등기명령"))
            .isEqualTo("전입신고는 어디서 하나요?");
        assertThat(RetrievalQuery.contextualQuestion("그럼 피자를 추천해줘", "임차권등기명령"))
            .isEqualTo("그럼 피자를 추천해줘");
    }
}
