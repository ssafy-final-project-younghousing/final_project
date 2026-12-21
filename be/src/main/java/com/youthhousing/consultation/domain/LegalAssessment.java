package com.youthhousing.consultation.domain;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 서버가 사실에서 바로 계산하는 판단 보조. AI에 맡기면 틀리기 쉬운 날짜 비교·순위·건물 상태 안내를 규칙으로 계산한다.
 * 프롬프트의 "[서버 계산 판단 보조]"와 결과 보정({@link ResultGuard}), 규칙 기반 분석기가 함께 쓴다.
 * <p>
 * 단순화한 기준이며 법률 판단이 아니다. 지역별 소액임차인 기준액처럼 서비스가 확인하지 않는 것은 계산하지 않고
 * "확인 필요"로 남긴다.
 *
 * @param opposableFrom 대항력 발생일 (전입신고 다음 날, 제3조 제1항). 모르거나 전입 불가면 null
 * @param priorityDate  우선변제 순위 기준일 (대항력 발생일과 확정일자 중 늦은 날). 둘 중 하나라도 모르면 null
 * @param seniority     등기상 권리와 임차인의 순위 비교
 * @param building      건물 상태. 모르면 null
 * @param notes         프롬프트에 넣을 문장 (모델이 따라야 하는 서버 계산 결과)
 */
public record LegalAssessment(LocalDate opposableFrom, LocalDate priorityDate, Seniority seniority,
                              BuildingStatus building, List<String> notes) {

    public enum Seniority {
        /** 등기상 앞선 권리 없음 */
        NONE_REGISTERED,
        /** 근저당이 있지만 날짜상 임차인이 앞섬 */
        TENANT_FIRST,
        /** 근저당이 임차인보다 앞섬 */
        MORTGAGE_FIRST,
        /** 같은 날 (접수 순서·시각에 따라 달라짐) */
        SAME_DAY,
        /** 판단할 사실이 부족함 */
        UNKNOWN
    }

    public LegalAssessment {
        notes = List.copyOf(notes);
    }

    public static LegalAssessment of(AnalysisInput input) {
        BuildingStatus building = enumValue(input.fact(FactKey.BUILDING_STATUS), BuildingStatus.class);
        boolean noMoveIn = building == BuildingStatus.NO_MOVE_IN;
        LocalDate moveIn = noMoveIn ? null : date(input.fact(FactKey.MOVE_IN_REPORT_DATE));
        LocalDate fixed = noMoveIn ? null : date(input.fact(FactKey.FIXED_DATE));
        LocalDate opposableFrom = moveIn == null ? null : moveIn.plusDays(1);
        LocalDate priorityDate = opposableFrom == null || fixed == null ? null
                : (opposableFrom.isAfter(fixed) ? opposableFrom : fixed);

        FactEntry rights = input.fact(FactKey.SENIOR_RIGHTS);
        LocalDate mortgage = date(input.fact(FactKey.SENIOR_MORTGAGE_DATE));
        LocalDate base = priorityDate != null ? priorityDate : opposableFrom;
        Seniority seniority = seniority(rights, mortgage, base, noMoveIn);

        List<String> notes = new ArrayList<>();
        notes.add(buildingNote(building));
        notes.add(opposabilityNote(noMoveIn, moveIn, opposableFrom));
        if (!noMoveIn) {
            notes.add(priorityNote(fixed, priorityDate));
        }
        notes.add(seniorityNote(seniority, mortgage, base, priorityDate != null));
        if (noMoveIn) {
            notes.add("제8조(소액임차인 최우선변제)도 경매신청 등기 전에 대항요건(주택 인도와 전입신고)을 갖춰야 하므로, 전입신고가 안 되는 곳에서는 "
                    + "받을 수 없습니다. 소액임차인 기준액 비교는 pendingChecks에 넣지 마세요. 임대차가 끝난 뒤 임차권등기명령으로 임차권등기를 마치면 "
                    + "그때부터 대항력과 우선변제권이 생기지만(제3조의3), 그보다 먼저 설정된 근저당보다는 뒤 순위입니다. 절차에 쓴다면 "
                    + "이 한계를 description에 함께 적으세요.");
        } else {
            notes.add("제8조(소액임차인 최우선변제)는 보증금이 지역별 기준액 이하인 임차인에게만 적용되고, 경매신청 등기 전에 "
                    + "대항요건을 갖춰야 합니다. 이 서비스는 지역별 기준액을 판단하지 않습니다. 제8조 조건을 쓴다면 status는 UNKNOWN이고, "
                    + "pendingChecks에 '주택임대차보호법 시행령의 지역별 소액임차인 기준액과 내 보증금 비교'를 넣으세요.");
        }
        notes.add(insuranceNote(input.fact(FactKey.DEPOSIT_INSURANCE)));
        LocalDate moveOut = date(input.fact(FactKey.MOVE_OUT_DATE));
        if (input.remaining() > 0 && moveOut != null && !noMoveIn) {
            notes.add("미반환 보증금 " + won(input.remaining()) + "이 남은 상태에서 " + moveOut + "에 퇴거(예정)합니다. "
                    + "보증금을 받기 전에 이사해 주민등록을 옮기면 대항력과 우선변제권을 잃을 수 있으므로, 이사 전에 "
                    + "임차권등기명령(제3조의3)을 신청하고 등기가 된 것을 확인하는 단계를 절차 앞쪽에 넣으세요.");
        }
        return new LegalAssessment(opposableFrom, priorityDate, seniority, building, notes);
    }

    private static Seniority seniority(FactEntry rights, LocalDate mortgage, LocalDate base, boolean noMoveIn) {
        if (rights.state() != FactState.KNOWN) {
            return Seniority.UNKNOWN;
        }
        if (SeniorRights.NONE.name().equals(rights.value())) {
            return Seniority.NONE_REGISTERED;
        }
        if (noMoveIn) {
            return Seniority.MORTGAGE_FIRST;  // 대항요건이 없어 임차인은 순위 자체가 없다
        }
        if (mortgage == null || base == null) {
            return Seniority.UNKNOWN;
        }
        if (mortgage.isBefore(base)) {
            return Seniority.MORTGAGE_FIRST;
        }
        return mortgage.isAfter(base) ? Seniority.TENANT_FIRST : Seniority.SAME_DAY;
    }

    private static String buildingNote(BuildingStatus building) {
        if (building == null) {
            return "건물 상태를 모릅니다. 법 적용 범위(제2조)와 관련해 판단을 단정하지 말고, pendingChecks에 "
                    + "'건축물대장에서 위반건축물 표시와 건물 용도 확인'(확인 자료: 건축물대장)을 넣으세요.";
        }
        return switch (building) {
            case NORMAL -> "건물은 주거용이고 위반건축물 표시가 없다고 답했습니다. 건물 상태로 인한 제한은 없는 것으로 보세요.";
            case VIOLATION -> "건축물대장에 위반건축물로 표시돼 있습니다. 실제로 주거용으로 쓰는 건물이면 주택임대차보호법이 "
                    + "적용될 수 있지만(제2조), 위반건축물은 전세보증금 반환보증 가입이나 전세대출이 제한될 수 있고 경매 때 "
                    + "매각 가격이 낮아질 수 있습니다. 건물 상태 조건은 UNKNOWN으로 두고, pendingChecks에 "
                    + "'위반 내용(불법 증축·용도 변경 등)과 시정 여부, 반환보증 가입 가능 여부 확인'을 넣으세요.";
            case NON_RESIDENTIAL -> "공부상 주거용이 아닌 용도(근린생활시설·사무실 등)입니다. 주택임대차보호법은 주거용 건물에 "
                    + "적용되며(제2조), 주거용인지는 공부상 용도보다 실제 사용 모습으로 판단될 수 있습니다. 법 적용 조건은 UNKNOWN으로 "
                    + "두고, pendingChecks에 '실제 주거로 사용한 증빙(주방·욕실 등 주거 구조, 전입신고, 사진)'을 넣으세요. "
                    + "법 적용이 확인되기 전에는 judgement를 CLAIMABLE로 하지 마세요.";
            case NO_MOVE_IN -> "전입신고가 안 되는 곳입니다. 대항력의 요건인 주민등록(제3조 제1항)을 갖출 수 없어 대항력과 "
                    + "우선변제권이 없는 것으로 판단하세요(관련 조건은 NOT_MET). 임대인에게 직접 반환을 청구하고 지급명령·"
                    + "보증금반환소송으로 받는 절차를 중심으로 안내하고, 반환보증에 가입하지 않았다면 judgement는 DIFFICULT입니다. "
                    + "pendingChecks에 '전세권설정등기 등 다른 보호 수단이 있었는지 확인'을 넣으세요.";
        };
    }

    private static String opposabilityNote(boolean noMoveIn, LocalDate moveIn, LocalDate opposableFrom) {
        if (noMoveIn) {
            return "전입신고를 할 수 없으므로 대항력(제3조 제1항) 조건은 NOT_MET입니다.";
        }
        if (moveIn == null) {
            return "전입신고일을 모르므로 대항력(제3조 제1항) 조건은 UNKNOWN입니다.";
        }
        return "대항력 발생일: " + opposableFrom + " (전입신고일 " + moveIn + "의 다음 날, 제3조 제1항). 주택 인도를 함께 마쳤다면 "
                + "대항력 조건은 MET입니다.";
    }

    private static String priorityNote(LocalDate fixed, LocalDate priorityDate) {
        if (fixed == null) {
            return "확정일자를 모르거나 받지 않았으므로 우선변제 요건(확정일자) 조건은 UNKNOWN입니다.";
        }
        if (priorityDate == null) {
            return "확정일자는 " + fixed + "이지만 대항력 발생일을 몰라 우선변제 순위 기준일을 정할 수 없습니다. 조건은 UNKNOWN입니다.";
        }
        return "우선변제 순위 기준일: " + priorityDate + " (대항력 발생일과 확정일자 " + fixed + " 중 늦은 날). "
                + "우선변제 요건(대항요건 + 확정일자) 조건은 MET입니다.";
    }

    private static String seniorityNote(Seniority seniority, LocalDate mortgage, LocalDate base, boolean priority) {
        String baseName = priority ? "임차인의 우선변제 순위 기준일" : "임차인의 대항력 발생일";
        return switch (seniority) {
            case NONE_REGISTERED -> "등기상 임차인보다 앞선 권리가 없다고 답했습니다. 순위 조건은 MET입니다.";
            case TENANT_FIRST -> "사용자는 앞선 권리가 있다고 답했지만, 근저당 설정일 " + mortgage + "이 " + baseName + " " + base
                    + "보다 늦습니다. 날짜상 임차인이 앞서므로 순위 조건은 MET입니다. pendingChecks에 '등기사항증명서 을구에서 "
                    + "근저당 접수일 다시 확인'을 넣으세요.";
            case MORTGAGE_FIRST -> mortgage == null
                    ? "임차인에게 대항요건이 없어 등기된 권리보다 앞설 수 없습니다. 순위 조건은 NOT_MET입니다."
                    : "근저당 설정일 " + mortgage + "이 " + baseName + " " + base + "보다 빠릅니다. 경매 때 근저당권자가 먼저 "
                    + "배당받으므로 순위 조건은 NOT_MET이고, 보증금 전액 회수가 어려울 수 있습니다.";
            case SAME_DAY -> "근저당 설정일과 " + baseName + "이 " + base + "로 같은 날입니다. 순위가 같거나 접수 시각에 따라 "
                    + "달라지므로 순위 조건은 UNKNOWN이고, pendingChecks에 '등기 접수 시각과 배당 순위를 법률 전문가에게 확인'을 넣으세요.";
            case UNKNOWN -> "앞선 권리 여부나 날짜를 몰라 순위 조건은 UNKNOWN입니다. pendingChecks에 '등기사항증명서 을구의 근저당 "
                    + "설정일 확인'을 넣으세요.";
        };
    }

    private static String insuranceNote(FactEntry insurance) {
        if (insurance.state() != FactState.KNOWN) {
            return "전세보증금 반환보증 가입 여부를 모릅니다. 반환보증 조건은 UNKNOWN이고 pendingChecks에 '보증서 확인'을 넣으세요.";
        }
        if (DepositInsurance.JOINED.name().equals(insurance.value())) {
            return "전세보증금 반환보증(HUG)에 가입했습니다. 보증 조건을 갖췄다면 보증기관에 보증이행을 청구할 수 있으므로 "
                    + "절차에 넣으세요.";
        }
        return "전세보증금 반환보증에 가입하지 않았습니다. 반환보증 조건은 NOT_MET입니다(보호 수단이 하나 없다는 뜻이며, "
                + "충족된 보호 요건으로 쓰면 안 됩니다).";
    }

    private static LocalDate date(FactEntry fact) {
        return fact.state() == FactState.KNOWN ? LocalDate.parse(fact.value()) : null;
    }

    private static <E extends Enum<E>> E enumValue(FactEntry fact, Class<E> type) {
        if (fact.state() != FactState.KNOWN) {
            return null;
        }
        try {
            return Enum.valueOf(type, fact.value());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String won(long amount) {
        return NumberFormat.getNumberInstance(Locale.KOREA).format(amount) + "원";
    }
}
