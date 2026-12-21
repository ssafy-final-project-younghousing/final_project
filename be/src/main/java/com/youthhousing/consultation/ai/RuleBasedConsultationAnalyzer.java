package com.youthhousing.consultation.ai;

import com.youthhousing.consultation.application.ConsultationAnalyzer;
import com.youthhousing.consultation.domain.AnalysisInput;
import com.youthhousing.consultation.domain.AnalysisResult.Condition;
import com.youthhousing.consultation.domain.AnalysisResult.PendingCheck;
import com.youthhousing.consultation.domain.AnalysisResult.Procedure;
import com.youthhousing.consultation.domain.AnalyzerOutput;
import com.youthhousing.consultation.domain.AnalyzerOutput.CitationDraft;
import com.youthhousing.consultation.domain.ConditionStatus;
import com.youthhousing.consultation.domain.DepositInsurance;
import com.youthhousing.consultation.domain.BuildingStatus;
import com.youthhousing.consultation.domain.FactEntry;
import com.youthhousing.consultation.domain.LegalAssessment;
import com.youthhousing.consultation.domain.FactKey;
import com.youthhousing.consultation.domain.FactState;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.domain.QuestionPlanner;
import com.youthhousing.consultation.domain.SourceChunk;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 모델 없이 규칙으로 만드는 예비 분석 ({@code consultation.analyzer=rule-based}).
 * 쓰임: GPU·모델이 없는 개발 환경, fe 화면 개발, 시연 대비. 결과 형식과 인용 검증은 AI 분석과 같다.
 * <p>
 * 판단 기준 (단순화한 것이며 법률 판단이 아니다):
 * <ul>
 *   <li>건물 상태: 주거용·위반 없음이면 충족, 위반건축물·비주거 용도면 확인 필요, 전입신고 불가면 미충족 (제2조)</li>
 *   <li>대항력: 전입신고일이 있으면 충족, 전입신고가 안 되는 곳이면 미충족 (주택임대차보호법 제3조 제1항)</li>
 *   <li>우선변제 요건: 확정일자가 있으면 충족</li>
 *   <li>선순위: {@link LegalAssessment}의 순위 비교를 따른다 (앞선 권리 없음·임차인이 앞섬이면 충족, 근저당이 앞서면 미충족)</li>
 *   <li>세 조건이 모두 충족되거나 HUG 반환보증에 가입했으면 CLAIMABLE, 선순위에서 밀리고 보증도 없으면 DIFFICULT,
 *       그 밖에는 NEEDS_MORE_INFO</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(prefix = "consultation", name = "analyzer", havingValue = "rule-based")
public class RuleBasedConsultationAnalyzer implements ConsultationAnalyzer {

    static final String MODEL_VERSION = "rule-based:v2";

    private static final String ARTICLE_2 = "제2조";
    private static final String ARTICLE_3 = "제3조 제1항";
    private static final String ARTICLE_3_3 = "제3조의3 제1항";
    private static final String ARTICLE_4 = "제4조 제2항";

    @Override
    public AnalyzerOutput analyze(AnalysisInput input, List<SourceChunk> sources) {
        Map<Long, CitationDraft> citations = new LinkedHashMap<>();

        LegalAssessment assessment = LegalAssessment.of(input);
        FactEntry insurance = input.fact(FactKey.DEPOSIT_INSURANCE);
        boolean noMoveIn = assessment.building() == BuildingStatus.NO_MOVE_IN;

        ConditionStatus building = assessment.building() == null ? ConditionStatus.UNKNOWN : switch (assessment.building()) {
            case NORMAL -> ConditionStatus.MET;
            case VIOLATION, NON_RESIDENTIAL -> ConditionStatus.UNKNOWN;
            case NO_MOVE_IN -> ConditionStatus.NOT_MET;
        };
        ConditionStatus opposability = noMoveIn ? ConditionStatus.NOT_MET
                : assessment.opposableFrom() != null ? ConditionStatus.MET : ConditionStatus.UNKNOWN;
        ConditionStatus fixedDate = noMoveIn ? ConditionStatus.NOT_MET
                : input.fact(FactKey.FIXED_DATE).state() == FactState.KNOWN ? ConditionStatus.MET : ConditionStatus.UNKNOWN;
        ConditionStatus seniority = switch (assessment.seniority()) {
            case NONE_REGISTERED, TENANT_FIRST -> ConditionStatus.MET;
            case MORTGAGE_FIRST -> ConditionStatus.NOT_MET;
            case SAME_DAY, UNKNOWN -> ConditionStatus.UNKNOWN;
        };
        ConditionStatus guarantee = switch (insurance.state()) {
            case KNOWN -> DepositInsurance.JOINED.name().equals(insurance.value()) ? ConditionStatus.MET : ConditionStatus.NOT_MET;
            case UNKNOWN, MISSING -> ConditionStatus.UNKNOWN;
        };

        List<Condition> conditions = List.of(
                new Condition("주거용 건물로 주택임대차보호법이 적용됨", building,
                        List.of(FactKey.BUILDING_STATUS), cite(sources, ARTICLE_2, citations)),
                new Condition("주택 인도와 전입신고를 마쳐 대항력을 갖춤", opposability,
                        List.of(FactKey.MOVE_IN_REPORT_DATE), cite(sources, ARTICLE_3, citations)),
                new Condition("임대차계약서에 확정일자를 받아 우선변제 요건을 갖춤", fixedDate,
                        List.of(FactKey.FIXED_DATE), List.of()),
                new Condition("내 우선변제 순위가 등기상 선순위 권리보다 앞섬", seniority,
                        List.of(FactKey.SENIOR_RIGHTS, FactKey.SENIOR_MORTGAGE_DATE, FactKey.MOVE_IN_REPORT_DATE, FactKey.FIXED_DATE),
                        List.of()),
                new Condition("전세보증금 반환보증(HUG)에 가입해 보증기관에 지급을 청구할 수 있음", guarantee,
                        List.of(FactKey.DEPOSIT_INSURANCE), List.of()));

        Judgement judgement;
        if ((building == ConditionStatus.MET && opposability == ConditionStatus.MET
                && fixedDate == ConditionStatus.MET && seniority == ConditionStatus.MET)
                || guarantee == ConditionStatus.MET) {
            judgement = Judgement.CLAIMABLE;
        } else if ((seniority == ConditionStatus.NOT_MET || noMoveIn) && guarantee == ConditionStatus.NOT_MET) {
            judgement = Judgement.DIFFICULT;
        } else {
            judgement = Judgement.NEEDS_MORE_INFO;
        }

        List<Procedure> procedures = new ArrayList<>();
        procedures.add(new Procedure(1, "임대인에게 반환 요청",
                "계약기간이 끝나도 보증금을 돌려받을 때까지 임대차관계는 유지됩니다. 미반환 보증금 " + input.remaining()
                        + "원의 지급을 내용증명 등 서면으로 요청합니다.",
                List.of("임대차계약서", "보증금 입금 내역"), cite(sources, ARTICLE_4, citations)));
        procedures.add(new Procedure(2, "임차권등기명령 신청",
                "보증금을 돌려받지 못한 채 이사해야 하면, 이사 전에 주택 소재지 관할 법원에 임차권등기명령을 신청하고 등기가 된 것을 확인합니다.",
                List.of("임대차계약서", "주민등록초본", "등기사항증명서"), cite(sources, ARTICLE_3_3, citations)));
        if (guarantee == ConditionStatus.MET) {
            procedures.add(new Procedure(3, "HUG 보증이행 청구",
                    "가입한 전세보증금 반환보증의 보증이행을 주택도시보증공사(HUG)에 청구합니다.",
                    List.of("보증서", "임대차계약서"), List.of()));
        }
        procedures.add(new Procedure(procedures.size() + 1, "지급명령 또는 보증금반환소송",
                "임대인이 계속 돌려주지 않으면 법원에 지급명령이나 보증금반환소송을 신청해 강제집행할 수 있는 근거(집행권원)를 받습니다.",
                List.of("임대차계약서", "내용증명", "보증금 입금 내역"), List.of()));

        List<PendingCheck> pendingChecks = new ArrayList<>(input.facts().stream()
                .filter(f -> f.key().answerable() && f.state() == FactState.UNKNOWN)
                .map(f -> new PendingCheck(f.label() + " 확인", QuestionPlanner.question(f.key()).evidenceDocument()))
                .toList());
        if (assessment.building() == BuildingStatus.VIOLATION || assessment.building() == BuildingStatus.NON_RESIDENTIAL) {
            // 위반건축물·비주거 용도라도 실제 주거로 쓰였으면 법이 적용될 수 있어, 실제 사용 형태를 확인해야 한다
            pendingChecks.add(new PendingCheck("건물의 위반 내용·용도와 실제 주거로 쓰는지 확인", "건축물대장"));
        }

        List<FactKey> used = input.facts().stream().filter(f -> f.state() != FactState.MISSING).map(FactEntry::key).toList();

        return new AnalyzerOutput(judgement, summary(judgement), used, conditions, procedures, List.of(), pendingChecks,
                List.copyOf(citations.values()));
    }

    @Override
    public String modelVersion() {
        return MODEL_VERSION;
    }

    private static String summary(Judgement judgement) {
        return switch (judgement) {
            case CLAIMABLE -> "확인된 사실로는 보증금을 돌려받을 수 있는 보호 요건을 갖춘 것으로 보입니다. 아래 절차대로 반환을 요청하세요.";
            case DIFFICULT -> "선순위 권리보다 순위가 늦고 반환보증도 없어 경매로 보증금 전액을 돌려받기 어려울 수 있습니다. 전문가 상담을 권합니다.";
            case NEEDS_MORE_INFO -> "판단에 필요한 사실이 일부 확인되지 않았습니다. 추가 확인 사항을 확인한 뒤 다시 분석해 주세요.";
        };
    }

    /** locator에 맞는 근거가 있으면 원문 전체를 인용으로 등록하고 그 ID를 돌려준다. 없으면 빈 목록 */
    private static List<Long> cite(List<SourceChunk> sources, String locator, Map<Long, CitationDraft> citations) {
        Optional<SourceChunk> chunk = sources.stream().filter(s -> locator.equals(s.locator())).findFirst();
        chunk.ifPresent(c -> citations.putIfAbsent(c.chunkId(), new CitationDraft(c.chunkId(), c.content())));
        return chunk.map(c -> List.of(c.chunkId())).orElse(List.of());
    }
}
