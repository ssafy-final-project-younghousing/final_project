package com.youthhousing.consultation.domain;

import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalysisResult.PrecedentComparison;
import com.youthhousing.consultation.domain.AnalysisResult.Procedure;
import com.youthhousing.consultation.domain.AnalyzerOutput.CitationDraft;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 분석 초안 검증 (DEC-32). AI가 쓴 인용과 판단을 서버 규칙으로 걸러 저장할 결과를 만든다.
 * <ol>
 *   <li>인용: 이번에 검색해 준 원문에 있고, 인용 구절이 그 원문에 그대로 들어 있을 때만 남긴다 (공백 차이는 무시)</li>
 *   <li>조건·절차·판례 비교가 가리키는 citationId 중 버려진 인용은 지운다</li>
 *   <li>남은 인용이 하나도 없으면 결과를 내지 않는다 → 호출하는 쪽이 FAILED(CITATION_UNVERIFIED)로 표시</li>
 *   <li>충족(MET)된 조건이 하나도 없는데 "청구 가능"이면 "추가 확인 필요"로 낮춘다 (확인되지 않은 사실로 단정 금지)</li>
 *   <li>remaining(서버 계산)과 disclaimer(고정 문구)는 서버가 넣는다</li>
 * </ol>
 */
public final class CitationVerifier {

    /** 이보다 짧은 인용은 어디에나 들어 있을 수 있어("임차인은" 등) 근거로 인정하지 않는다 */
    static final int MIN_QUOTE_LENGTH = 10;

    private CitationVerifier() {
    }

    public record VerifiedAnalysis(AnalysisResult result, List<CitationDraft> citations) {
    }

    public static Optional<VerifiedAnalysis> verify(AnalyzerOutput output, List<SourceChunk> sources, long remaining) {
        Map<Long, SourceChunk> byId = sources.stream()
                .collect(Collectors.toMap(SourceChunk::chunkId, Function.identity(), (a, b) -> a));

        Map<Long, CitationDraft> kept = new LinkedHashMap<>();
        for (CitationDraft draft : nullSafe(output.citations())) {
            if (draft == null || draft.quotedText() == null) {
                continue;
            }
            SourceChunk chunk = byId.get(draft.chunkId());
            String quote = normalize(draft.quotedText());
            if (chunk == null || quote.length() < MIN_QUOTE_LENGTH || !normalize(chunk.content()).contains(quote)) {
                continue;
            }
            kept.putIfAbsent(chunk.chunkId(), new CitationDraft(chunk.chunkId(), draft.quotedText().strip()));
        }
        if (kept.isEmpty()) {
            return Optional.empty();
        }
        Set<Long> verified = kept.keySet();

        List<Condition> conditions = nullSafe(output.conditions()).stream()
                .filter(c -> c != null && c.description() != null)
                .map(c -> new Condition(c.description(),
                        c.status() == null ? ConditionStatus.UNKNOWN : c.status(),
                        distinct(c.factKeys()), onlyVerified(c.citationIds(), verified)))
                .toList();

        List<Procedure> sorted = nullSafe(output.procedures()).stream()
                .filter(p -> p != null && p.title() != null)
                .sorted(Comparator.comparingInt(Procedure::order))
                .toList();
        List<Procedure> procedures = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Procedure p = sorted.get(i);
            procedures.add(new Procedure(i + 1, p.title(), p.description() == null ? "" : p.description(),
                    nullSafe(p.documents()).stream().filter(d -> d != null && !d.isBlank()).toList(),
                    onlyVerified(p.citationIds(), verified)));
        }

        List<PrecedentComparison> comparisons = nullSafe(output.precedentComparisons()).stream()
                .filter(pc -> pc != null && verified.contains(pc.citationId())
                        && byId.get(pc.citationId()).sourceType() == SourceType.PRECEDENT)
                .toList();

        Judgement judgement = output.judgement() == null ? Judgement.NEEDS_MORE_INFO : output.judgement();
        boolean anyMet = conditions.stream().anyMatch(c -> c.status() == ConditionStatus.MET);
        if (judgement == Judgement.CLAIMABLE && !anyMet) {
            judgement = Judgement.NEEDS_MORE_INFO;
        }

        AnalysisResult result = new AnalysisResult(judgement,
                output.summary() == null ? "" : output.summary().strip(),
                remaining,
                distinct(output.usedFactKeys()),
                conditions,
                procedures,
                comparisons,
                nullSafe(output.pendingChecks()).stream().filter(pc -> pc != null && pc.description() != null).toList(),
                AnalysisResult.DISCLAIMER);
        return Optional.of(new VerifiedAnalysis(result, List.copyOf(kept.values())));
    }

    /** 연속된 공백(줄바꿈 포함)을 한 칸으로 */
    static String normalize(String text) {
        return text == null ? "" : text.strip().replaceAll("\\s+", " ");
    }

    private static List<Long> onlyVerified(List<Long> ids, Set<Long> verified) {
        return nullSafe(ids).stream().filter(id -> id != null && verified.contains(id)).distinct().toList();
    }

    private static <T> List<T> distinct(List<T> values) {
        return nullSafe(values).stream().filter(v -> v != null).distinct().toList();
    }

    private static <T> List<T> nullSafe(List<T> values) {
        return values == null ? List.of() : values;
    }
}
