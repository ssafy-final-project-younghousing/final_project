package com.youthhousing.housing.application.result.homecard;

import java.util.List;

public record HousingAnswer(
        Long logId,
        HousingAnswerStatus status,
        List<String> pros,
        List<String> cautions,
        List<String> preContractChecklist,
        GroundedNumbers groundedNumbers,
        String disclaimer,
        String reason,
        Integer sampleCount) {}
