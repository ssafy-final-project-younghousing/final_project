package com.youthhousing.housing.application.result.expense;

import java.util.List;

public record SimulationResult(
    String calculationVersion,
    SimulationBaseline baseline,
    List<ScenarioResult> scenarios) {}
