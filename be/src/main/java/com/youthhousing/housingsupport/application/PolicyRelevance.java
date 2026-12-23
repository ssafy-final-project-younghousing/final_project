package com.youthhousing.housingsupport.application;

import com.youthhousing.housingsupport.api.policy.dto.response.PolicyItem;
import com.youthhousing.housingsupport.api.profile.dto.request.HousingProfileRequest;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

final class PolicyRelevance {
    private PolicyRelevance() {}

    static boolean personalized(HousingProfileRequest p) {
        return p.ageBand() != null || p.householdType() != null || p.householdSize() != null
            || p.incomeBand() != null || p.isHomeless() != null;
    }

    static List<String> topics(HousingProfileRequest p, PolicyItem item, String target) {
        var text = (item.title() + " " + Objects.toString(item.summarySnippet(), "") + " " + target)
            .replaceAll("\\s+", "");
        var matches = new ArrayList<String>();
        if (p.ageBand() == AgeBand.AGE_19_34 || p.ageBand() == AgeBand.AGE_35_39
            || p.householdType() == HouseholdType.YOUTH_SINGLE) {
            if (text.replace("청소년", "").contains("청년")) matches.add("청년");
        }
        if (p.ageBand() == AgeBand.UNDER_19 && text.contains("청소년")) matches.add("청소년");
        if (p.householdType() == HouseholdType.NEWLYWED && text.contains("신혼")) matches.add("신혼");
        if (p.householdType() == HouseholdType.MULTI_CHILD && text.contains("다자녀")) matches.add("다자녀");
        if (p.householdSize() != null || p.householdType() == HouseholdType.SINGLE
            || p.householdType() == HouseholdType.YOUTH_SINGLE) {
            String size = Objects.requireNonNullElse(p.householdSize(), 1) + "인가구";
            if (text.matches("(?s).*(?<![0-9])" + size + ".*")) matches.add(size);
        }
        if (p.incomeBand() == IncomeBand.BELOW_50 && text.contains("저소득")) matches.add("저소득");
        if (Boolean.TRUE.equals(p.isHomeless()) && text.contains("무주택")) matches.add("무주택");
        return List.copyOf(matches);
    }

    private static int score(PolicyItem item) {
        int score = 0;
        for (String topic : item.matchedTopics()) {
            score += item.title().replace(" ", "").contains(topic) ? 4 : 1;
        }
        return score;
    }

    static final Comparator<PolicyItem> ORDER = Comparator
        .comparingInt((PolicyItem item) -> switch (item.matchState()) {
            case LIKELY -> 0;
            case REVIEW_REQUIRED -> 1;
            case NOT_ELIGIBLE -> 2;
        })
        .thenComparing(Comparator.comparingInt(PolicyRelevance::score).reversed());
}
