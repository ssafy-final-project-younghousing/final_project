package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.domain.AnalysisInput;
import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 검색 질의 확장만 수행한다. 법률 판단·금액 계산이나 원문 생성은 하지 않는다. */
public record RetrievalQuery(
    String text,
    String focus) {

    /** 부분 일치 대체 검색에 넘기는 검색어 수 상한. SQL 길이와 점수 계산량을 제한한다. */
    static final int MAX_KEYWORDS = 12;

    /** 단어 끝에서 떼어 낼 조사·어미. 긴 것부터 비교한다. */
    private static final List<String> PARTICLES = List.of(
        "에서", "에게", "으로", "까지", "부터", "인데", "는데",
        "와", "과", "은", "는", "이", "가", "을", "를", "에", "의", "도", "로", "만");

    /** 어느 원문에나 들어갈 수 있어 순위를 흐리는 말. 조사를 뗀 뒤 비교한다. */
    private static final Set<String> STOPWORDS = Set.of(
        "있어", "있나요", "있는", "있을", "있을까요", "어떤", "무엇", "무엇인가요", "지금", "어떻게",
        "해야", "하나요", "하면", "되나요", "인가요", "알려주세요", "받을", "받았", "않았", "했는데",
        "그리고", "그럼", "저는", "제가", "어디서", "어디에", "언제", "얼마");

    private static final List<List<String>> TOPICS = List.of(
        List.of("임차권", "이사", "퇴거", "임차권등기명령 등기 반환"),
        List.of("전입", "대항", "주민등록", "전입신고 주민등록 인도 대항력"),
        List.of("확정", "우선", "순위", "근저당", "경매", "담보", "소액", "우선 변제 담보물권 경매"),
        List.of("위반", "건물", "용도", "주거용", "적용", "주거용 건물 적용 범위"),
        List.of("만료", "종료", "기간", "갱신", "임대차기간 반환 존속"),
        List.of("서류", "준비", "다음", "절차", "행동", "내용증명", "임차권등기명령 보증금 반환"),
        List.of("보증금", "반환", "임대차 보증금 반환"));

    /** 주제가 생략된 짧은 후속 질문만 직전 검증 답변의 질문에 연결한다. 새 주제는 섞지 않는다. */
    public static String contextualQuestion(String question, String previousQuestion) {
        String compact = Normalizer.normalize(question, Normalizer.Form.NFKC)
            .replaceAll("[\\s?!？!]", "");
        boolean continuation = List.of("더자세히알려주세요", "조금더자세히알려주세요", "그다음은요",
            "그럼어떻게해야하나요", "어디에신청하나요", "어디서확인하나요",
            "그서류는어디서발급받나요").contains(compact);
        return continuation && previousQuestion != null && !previousQuestion.isBlank()
            ? previousQuestion + " " + question : question;
    }

    public static RetrievalQuery forAnalysis(AnalysisInput input) {
        StringBuilder terms = new StringBuilder("임대차기간 보증금 반환 임차권등기명령");
        input.facts().forEach(fact -> {
            switch (fact.key()) {
                case BUILDING_STATUS -> terms.append(" 주거용 건물 적용 범위");
                case MOVE_IN_REPORT_DATE -> terms.append(" 전입신고 주민등록 대항력");
                case FIXED_DATE, SENIOR_RIGHTS, SENIOR_MORTGAGE_DATE -> terms.append(" 우선 변제 담보물권 경매");
                default -> { }
            }
        });
        return new RetrievalQuery(terms.toString(), "");
    }

    public static RetrievalQuery forQuestion(String question) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        String focus = "";
        for (List<String> topic : TOPICS) {
            if (topic.subList(0, topic.size() - 1).stream().anyMatch(normalized::contains)) {
                String expansion = topic.getLast();
                terms.add(expansion);
                if (focus.isEmpty()) focus = expansion.split(" ")[0];
            }
        }
        // 낯선 질문도 SQL 파라미터로 검색하되, 관계없는 경우 원문을 임의로 보충하지 않는다.
        terms.add(normalized.replaceAll("[^\\p{L}\\p{N} ]", " ").strip());
        return new RetrievalQuery(String.join(" ", terms), focus);
    }

    /**
     * 부분 일치 대체 검색용 검색어. 전문검색이 결과를 못 낼 때(TiDB 미지원·인덱스 미준비, 조사가 붙은 한국어 등)
     * 원문에 글자 그대로 들어 있는지만 본다. 확장 주제어가 앞에 오므로 상한에 걸려도 핵심어가 남는다.
     */
    public List<String> keywords() {
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        for (String raw : text.replaceAll("[^\\p{L}\\p{N} ]", " ").split("\\s+")) {
            String word = stripParticle(raw);
            if (word.length() >= 2 && !STOPWORDS.contains(word) && !STOPWORDS.contains(raw)) {
                keywords.add(word);
            }
            if (keywords.size() == MAX_KEYWORDS) break;
        }
        return List.copyOf(keywords);
    }

    /** "전입신고와" → "전입신고". 남는 말이 두 글자 미만이면 떼지 않는다("인도"의 "도" 등). */
    static String stripParticle(String word) {
        for (String particle : PARTICLES) {
            if (word.endsWith(particle) && word.length() - particle.length() >= 2) {
                return word.substring(0, word.length() - particle.length());
            }
        }
        return word;
    }
}
