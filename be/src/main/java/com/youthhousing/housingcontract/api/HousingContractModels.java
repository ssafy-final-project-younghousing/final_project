package com.youthhousing.housingcontract.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** F1·F2 설계 프로필 DTO. 금액 접미사 Won/Manwon, 비율은 연 %를 구분합니다. */
public final class HousingContractModels {
    private HousingContractModels() {}

    public enum ComparisonStatus { NORMAL, INSUFFICIENT, UNAVAILABLE }

    public enum RateStatus { AVAILABLE, NO_DATA, STALE, UNAVAILABLE }

    public enum PolicyComparisonStatus { READY, NO_CHANGE, NO_MATCH, INCOMPLETE }

    public enum HousingAnswerStatus { SUCCEEDED, DEFERRED_INSUFFICIENT_DATA, GUARDRAIL_BLOCKED }

    public enum QaStatus { SUCCEEDED, GUARDRAIL_BLOCKED }

    public record PageResult<T>(
            List<T> items,
            int page,
            int size,
            long total,
            boolean hasMore
    ) {}

    public enum PropertyType { ALL, APARTMENT, MULTI_FAMILY, OFFICETEL, SINGLE_FAMILY }

    public enum HomePropertyType { APARTMENT, MULTI_FAMILY, OFFICETEL, SINGLE_FAMILY }

    public enum HomeLeaseType { WOLSE, JEONSE }

    public enum LeaseType { WOLSE, JEONSE, ALL }

    public enum RepaymentType { INTEREST_ONLY, EQUAL_P_I, MANUAL }

    public enum AgeBand { UNDER_19, AGE_19_34, AGE_35_39, AGE_40_PLUS }

    public enum IncomeBand { BELOW_50, BETWEEN_50_100, BETWEEN_100_150, ABOVE_150 }

    public enum HouseholdType { SINGLE, YOUTH_SINGLE, NEWLYWED, MULTI_CHILD, GENERAL }

    public enum MatchState { LIKELY, REVIEW_REQUIRED, NOT_ELIGIBLE }

    public record ProfileInput(
            AgeBand ageBand,
            Integer birthYear,
            String regionSido,
            String regionSigungu,
            @Pattern(regexp = "[0-9]{10}") String bjdCode,
            @Size(max = 5) List<@Valid Region> preferredRegions,
            HouseholdType householdType,
            @Positive Integer householdSize,
            IncomeBand incomeBand,
            Boolean isHomeless
    ) {}

    public record Region(
            String regionSido,
            String regionSigungu,
            @Pattern(regexp = "[0-9]{10}") String bjdCode
    ) {}

    public record ProfileView(
            boolean exists,
            AgeBand ageBand,
            Integer birthYear,
            String regionSido,
            String regionSigungu,
            String bjdCode,
            List<@Valid Region> preferredRegions,
            HouseholdType householdType,
            Integer householdSize,
            IncomeBand incomeBand,
            Boolean isHomeless,
            Instant updatedAt
    ) {}

    public record ExpenseInput(
            @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long monthlyRentManwon,
            @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long maintenanceFeeManwon,
            @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long loanPrincipalManwon,
            @NotNull @PositiveOrZero BigDecimal loanAnnualRatePct,
            @NotNull RepaymentType loanRepaymentType,
            @Positive Integer loanTermMonths,
            @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long manualLoanPaymentManwon,
            IncomeBand incomeBand
    ) {
        @AssertTrue(message = "상환방식에 맞는 월 납입액과 기간을 입력하세요.")
        @com.fasterxml.jackson.annotation.JsonIgnore
        @Schema(hidden = true)
        public boolean isRepaymentConfigurationValid() {
            if (loanRepaymentType == null) return true;
            return switch (loanRepaymentType) {
                case MANUAL -> manualLoanPaymentManwon != null;
                case EQUAL_P_I -> loanTermMonths != null && manualLoanPaymentManwon == null;
                case INTEREST_ONLY -> manualLoanPaymentManwon == null;
            };
        }
    }

    public record ExpenseSnapshot(
            Long expenseAnalysisId,
            Long homeCardId,
            @Schema(description = "금액 · 만원 정수") Long monthlyRentManwon,
            @Schema(description = "금액 · 만원 정수") Long maintenanceFeeManwon,
            @Schema(description = "금액 · 만원 정수") Long loanPrincipalManwon,
            BigDecimal loanAnnualRatePct,
            RepaymentType loanRepaymentType,
            Integer loanTermMonths,
            @Schema(description = "금액 · 만원 정수") Long manualLoanPaymentManwon,
            IncomeBand incomeBand,
            @Schema(description = "금액 · 원 정수") long calculatedLoanPaymentWon,
            @Schema(description = "금액 · 원 정수") long totalMonthlyBurdenWon,
            @Schema(description = "금액 · 만원 정수") long calculatedLoanPaymentManwon,
            @Schema(description = "금액 · 만원 정수") long totalMonthlyBurdenManwon,
            Integer comparisonSampleCount,
            @Schema(description = "금액 · 만원 정수") Long comparisonMedianRentManwon,
            boolean isStaleComparedToCard,
            Instant createdAt
    ) {}

    public record ScenarioInput(
            @NotBlank @Size(min = 1, max = 40) @Pattern(regexp = "[A-Za-z0-9-]+") String scenarioKey,
            @NotNull @Valid ExpenseInput input
    ) {}

    public record SimulationInput(
            @NotNull @Valid ExpenseInput baseline,
            @NotNull @Size(min = 1, max = 5) List<@Valid ScenarioInput> scenarios
    ) {
        @AssertTrue(message = "scenarioKey는 요청 안에서 중복될 수 없습니다.")
        @com.fasterxml.jackson.annotation.JsonIgnore
        @Schema(hidden = true)
        public boolean isScenarioKeysUnique() {
            return scenarios == null || scenarios.stream().filter(java.util.Objects::nonNull)
                    .map(ScenarioInput::scenarioKey).distinct().count() == scenarios.size();
        }
    }

    public record ScenarioResult(
            String scenarioKey,
            @Valid ExpenseInput input,
            @Schema(description = "금액 · 원 정수") long calculatedLoanPaymentWon,
            @Schema(description = "금액 · 원 정수") long totalMonthlyBurdenWon,
            @Schema(description = "금액 · 만원 정수") long calculatedLoanPaymentManwon,
            @Schema(description = "금액 · 만원 정수") long totalMonthlyBurdenManwon,
            @Schema(description = "금액 · 원 정수") long deltaMonthlyBurdenWon,
            @Schema(description = "금액 · 만원 정수") long deltaMonthlyBurdenManwon
    ) {}

    public record SimulationResult(
            String calculationVersion,
            SimulationBaseline baseline,
            List<ScenarioResult> scenarios
    ) {}

    public record AddressItem(
            String addressText,
            String roadAddressText,
            String buildingName,
            String bjdCode,
            String sggCode,
            String bjdongCode,
            String platGbCd,
            String bun,
            String ji,
            String umdName,
            boolean isDetailedParcel
    ) {}

    public record AddressResult(
            List<AddressItem> items,
            boolean hasMore
    ) {}

    public record BuildingView(
            Long buildingLedgerId,
            String mgmBldrgstPk,
            String titleKind,
            String buildingName,
            String mainPurposeName,
            String etcPurpose,
            String structureName,
            String useApprovalYmd,
            Integer groundFloors,
            Integer undergroundFloors,
            Integer householdCnt,
            BigDecimal totalAreaM2,
            BigDecimal platAreaM2,
            boolean isViolationChecked,
            String noticeMessage,
            Instant fetchedAt,
            String cacheStatus
    ) {}

    public record HomeInput(
            String cardLabel,
            @NotBlank String addressText,
            @NotBlank @Pattern(regexp = "[0-9]{10}") String bjdCode,
            @NotBlank @Pattern(regexp = "[0-9]{5}") String sggCode,
            @NotBlank @Pattern(regexp = "[0-9]{5}") String bjdongCode,
            @Pattern(regexp = "[012]") String platGbCd,
            @Pattern(regexp = "[0-9][0-9]?[0-9]?[0-9]?") String bun,
            @Pattern(regexp = "[0-9][0-9]?[0-9]?[0-9]?") String ji,
            @NotBlank String umdName,
            @NotNull HomePropertyType propertyType,
            HomeLeaseType leaseType,
            @NotNull @Positive BigDecimal areaM2,
            @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long depositManwon,
            @Schema(description = "금액 · 만원 정수") @NotNull @PositiveOrZero Long monthlyRentManwon,
            @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long maintenanceFeeManwon,
            @Positive Long buildingLedgerId
    ) {}

    public record HomePatch(
            String cardLabel,
            HomePropertyType propertyType,
            HomeLeaseType leaseType,
            @Positive BigDecimal areaM2,
            @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long depositManwon,
            @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long monthlyRentManwon,
            @Schema(description = "금액 · 만원 정수") @PositiveOrZero Long maintenanceFeeManwon,
            @Positive Long buildingLedgerId
    ) {}

    public record HomeItem(
            long homeCardId,
            String cardLabel,
            String addressText,
            String bjdCode,
            String sggCode,
            String bjdongCode,
            String platGbCd,
            String bun,
            String ji,
            String umdName,
            HomePropertyType propertyType,
            HomeLeaseType leaseType,
            BigDecimal areaM2,
            @Schema(description = "금액 · 만원 정수") Long depositManwon,
            @Schema(description = "금액 · 만원 정수") Long monthlyRentManwon,
            @Schema(description = "금액 · 만원 정수") Long maintenanceFeeManwon,
            Long buildingLedgerId,
            Long latestExpenseAnalysisId,
            Instant termsUpdatedAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record HomeDetail(
            HomeItem card,
            BuildingView buildingSummary,
            ExpenseSnapshot latestExpenseSummary
    ) {}

    public record HomeChanged(
            HomeItem card,
            boolean expenseStaleUpdated
    ) {}

    public record TransactionItem(
            long id,
            PropertyType propertyType,
            LeaseType leaseType,
            String buildingName,
            String houseSubType,
            BigDecimal areaM2,
            String areaKind,
            Integer floor,
            LocalDate dealDate,
            @Schema(description = "금액 · 만원 정수") Long depositManwon,
            @Schema(description = "금액 · 만원 정수") Long monthlyRentManwon,
            String contractType,
            String useRrRight
    ) {}

    public record Dong(
            String bjdCode,
            String sggCode,
            String bjdongCode,
            String sidoName,
            String sigunguName,
            String umdName
    ) {}

    public record RentSummary(
            @Schema(description = "금액 · 만원 정수") Long minRentManwon,
            @Schema(description = "금액 · 만원 정수") Long p25RentManwon,
            @Schema(description = "금액 · 만원 정수") Long medianRentManwon,
            @Schema(description = "금액 · 만원 정수") Long p75RentManwon,
            @Schema(description = "금액 · 만원 정수") Long maxRentManwon,
            @Schema(description = "금액 · 만원 정수") Long medianDepositManwon
    ) {}

    public record ClusterItem(
            String bjdCode,
            String sggCode,
            String bjdongCode,
            String sidoName,
            String sigunguName,
            String umdName,
            BigDecimal centerLat,
            BigDecimal centerLng,
            String coordSource,
            int txCount,
            @Schema(description = "금액 · 만원 정수") Long medianDepositManwon,
            @Schema(description = "금액 · 만원 정수") Long medianRentManwon,
            ClusterSummary wolseSummary,
            ClusterSummary jeonseSummary,
            String sampleStatus
    ) {}

    public record ClusterResult(
            LeaseType leaseType,
            String areaBucket,
            int months,
            List<ClusterItem> items
    ) {}

    public record TransactionResult(
            Dong dong,
            String sampleStatus,
            int sampleCount,
            RentSummary summary,
            List<TransactionItem> items,
            int page,
            int size,
            long total,
            boolean hasMore
    ) {}

    public record ComparisonCriteria(
            PropertyType propertyType,
            LeaseType leaseType,
            String areaBucket,
            String sggCode,
            String umdName,
            int months,
            BigDecimal areaM2,
            BigDecimal areaTolerancePct
    ) {}

    public record ComparisonSummary(
            @Schema(description = "금액 · 만원 정수") Long depositP25Manwon,
            @Schema(description = "금액 · 만원 정수") Long depositMedianManwon,
            @Schema(description = "금액 · 만원 정수") Long depositP75Manwon,
            @Schema(description = "금액 · 만원 정수") Long rentMinManwon,
            @Schema(description = "금액 · 만원 정수") Long rentP25Manwon,
            @Schema(description = "금액 · 만원 정수") Long rentMedianManwon,
            @Schema(description = "금액 · 만원 정수") Long rentP75Manwon,
            @Schema(description = "금액 · 만원 정수") Long rentMaxManwon
    ) {}

    public record ComparisonResult(
            long homeCardId,
            ComparisonStatus status,
            Instant asOf,
            int sampleCount,
            LeaseType leaseType,
            String areaBasis,
            ComparisonCriteria criteria,
            ComparisonSummary summary,
            BuildingView buildingSummary,
            List<TransactionItem> items
    ) {}

    public record HousingQuestion(
            @Positive Long expenseAnalysisId,
            @Size(min = 2, max = 500) String focusQuestion
    ) {}

    public record GroundedNumbers(
            @Schema(description = "금액 · 만원 정수") Long myRentManwon,
            @Schema(description = "금액 · 만원 정수") Long medianRentManwon,
            int sampleCount,
            @Schema(description = "금액 · 만원 정수") Long totalMonthlyBurdenManwon,
            @Schema(description = "금액 · 원 정수") Long totalMonthlyBurdenWon
    ) {}

    public record HousingAnswer(
            Long logId,
            HousingAnswerStatus status,
            List<String> pros,
            List<String> cautions,
            List<String> preContractChecklist,
            GroundedNumbers groundedNumbers,
            String disclaimer,
            String reason,
            Integer sampleCount
    ) {}

    public record RateItem(
            String bankName,
            String hfHouseTypeCode,
            BigDecimal avgAnnualRatePct,
            BigDecimal weightedAvgAnnualRatePct,
            BigDecimal minAnnualRatePct,
            BigDecimal maxAnnualRatePct,
            Integer sampleCount
    ) {}

    public record RateResult(
            String source,
            String requestedPeriod,
            Instant fetchedAt,
            RateStatus status,
            List<String> appliedFilters,
            List<String> omittedFilters,
            List<RateItem> items,
            String disclaimer
    ) {}

    public record IncomeRow(
            int householdSize,
            @Schema(description = "금액 · 원 정수") long medianMonthlyWon,
            @Schema(description = "금액 · 원 정수") long pct50Won,
            @Schema(description = "금액 · 원 정수") long pct100Won,
            @Schema(description = "금액 · 원 정수") long pct150Won
    ) {}

    public record IncomeTable(
            int baseYear,
            String sourceNotice,
            List<IncomeRow> items
    ) {}

    public record RuleCheck(
            String ruleKey,
            String checkResult,
            String evidenceExcerpt
    ) {}

    public record PolicyItem(
            long policyId,
            long policyVersionId,
            int versionNo,
            String title,
            String source,
            String regionSido,
            String regionSigungu,
            String deptName,
            String supportCycle,
            String provisionType,
            String onlineApplyYn,
            String summarySnippet,
            MatchState matchState,
            List<RuleCheck> ruleChecks,
            String detailUrl,
            String effectiveStartYmd,
            String effectiveEndYmd,
            Instant lastCheckedAt
    ) {}

    public record PolicyRecommendations(
            Instant asOf,
            BigDecimal profileCompleteness,
            List<PolicyItem> items,
            int page,
            int size,
            long total,
            boolean hasMore
    ) {}

    public record PolicyBlocks(
            String summaryText,
            String targetText,
            String selectionText,
            String benefitText,
            String applicationText,
            String contactText
    ) {}

    public record PolicyResource(
            Long id,
            String resourceType,
            String title,
            String description,
            String resourceUrl,
            int displayOrder
    ) {}

    public record PolicyDetail(
            long policyId,
            long policyVersionId,
            int versionNo,
            String title,
            String source,
            String regionSido,
            String regionSigungu,
            String deptName,
            String supportCycle,
            String provisionType,
            String applyMethod,
            String onlineApplyYn,
            String detailUrl,
            String sourceModifiedYmd,
            String effectiveStartYmd,
            String effectiveEndYmd,
            PolicyBlocks blocks,
            List<PolicyResource> resources,
            Instant lastCheckedAt
    ) {}

    public record PolicyQuestion(
            @Positive Long policyVersionId,
            @NotBlank @Size(min = 2, max = 500) String userQuestion
    ) {}

    public record NoticeQuestion(
            @NotBlank @Size(min = 2, max = 500) String userQuestion
    ) {}

    public record Citation(
            Long resourceId,
            String sectionLabel,
            String excerpt,
            String sourceUrl
    ) {}

    public record RequiredForm(
            String title,
            String downloadUrl
    ) {}

    public record PolicyAnswer(
            Long logId,
            long policyId,
            long policyVersionId,
            QaStatus status,
            String answer,
            List<Citation> citations,
            List<RequiredForm> requiredForms,
            String disclaimer
    ) {}

    public record NoticeAnswer(
            Long logId,
            long noticeId,
            int activeVersionNo,
            QaStatus status,
            String answer,
            List<Citation> citations,
            String metadataScopeNotice,
            String disclaimer
    ) {}

    public record NoticeItem(
            long noticeId,
            String noticeKind,
            String pblancId,
            String houseSn,
            String title,
            String statusName,
            String supplyInsttName,
            String houseTypeName,
            String supplyTypeName,
            String brtcCode,
            String brtcName,
            String signguCode,
            String signguName,
            String complexName,
            String beginYmd,
            String endYmd,
            String winnerAnnounceYmd,
            Integer totalSupplyCount,
            Integer unitOptionCount,
            @Schema(description = "금액 · 원 정수") Long minDepositWon,
            @Schema(description = "금액 · 원 정수") Long minMonthlyRentWon,
            boolean amountUnitVerified,
            String noticeUrl,
            int activeVersionNo,
            Instant lastCheckedAt
    ) {}

    public record NoticeDetail(
            long noticeId,
            String noticeKind,
            String pblancId,
            String houseSn,
            String beforePblancId,
            String statusName,
            String title,
            String supplyInsttName,
            String houseTypeName,
            String supplyTypeName,
            String brtcCode,
            String brtcName,
            String signguCode,
            String signguName,
            String fullAddress,
            String roadName,
            String refLegalDongName,
            String pnu,
            String complexName,
            String heatMethodName,
            Integer totalHouseholdCount,
            Integer supplyHoCount,
            String rcritPblancYmd,
            String beginYmd,
            String endYmd,
            String winnerAnnounceYmd,
            Integer totalSupplyCount,
            String minDepositRaw,
            String minMonthlyRentRaw,
            String minDownPaymentRaw,
            String minMidPaymentRaw,
            String minBalanceRaw,
            @Schema(description = "금액 · 원 정수") Long minDepositWon,
            @Schema(description = "금액 · 원 정수") Long minMonthlyRentWon,
            boolean amountUnitVerified,
            String unitNoticeMessage,
            String noticeUrl,
            String pcUrl,
            String mobileUrl,
            String contactText,
            int activeVersionNo,
            Instant lastCheckedAt
    ) {}

    public record PolicyComparisonInput(
            @NotNull @Valid ProfileInput baseline,
            @NotNull @Valid ProfileChanges changes,
            String expectedComparisonBasisHash,
            @PositiveOrZero Integer page,
            @Min(1) @Max(50) Integer size
    ) {}

    public record RuleDiff(
            String ruleKey,
            String before,
            String after,
            String evidenceExcerpt
    ) {}

    public record PolicyDifference(
            long policyId,
            long policyVersionId,
            String title,
            MatchState beforeState,
            MatchState afterState,
            String changeType,
            List<RuleDiff> ruleDiffs,
            String detailUrl
    ) {}

    public record DifferenceCounts(
            int newLikely,
            int lostLikely,
            int reviewRequired,
            int unchanged
    ) {}

    public record PolicyComparison(
            Instant asOf,
            String comparisonBasisHash,
            PolicyComparisonStatus status,
            ProfileInput effectiveBaseline,
            ProfileInput effectiveScenario,
            List<String> changedFields,
            DifferenceCounts counts,
            List<PolicyDifference> items,
            int page,
            int size,
            long total,
            boolean hasMore
    ) {}

    public record SimulationBaseline(
            @Valid ExpenseInput input,
            @Schema(description = "금액 · 원 정수") long calculatedLoanPaymentWon,
            @Schema(description = "금액 · 원 정수") long totalMonthlyBurdenWon,
            @Schema(description = "금액 · 만원 정수") long calculatedLoanPaymentManwon,
            @Schema(description = "금액 · 만원 정수") long totalMonthlyBurdenManwon
    ) {}

    public record ClusterSummary(
            int txCount,
            @Schema(description = "금액 · 만원 정수") Long medianDepositManwon,
            @Schema(description = "금액 · 만원 정수") Long medianRentManwon
    ) {}

    /** Setter 호출 여부로 생략(유지)과 null(해제)을 구분합니다. 서버 메타는 JSON에 노출하지 않습니다. */
    public static final class ProfileChanges {
        private final java.util.Set<String> providedFields = new java.util.HashSet<>();
        @com.fasterxml.jackson.annotation.JsonIgnore
        public java.util.Set<String> providedFields() { return java.util.Set.copyOf(providedFields); }
        private AgeBand ageBand;
        public AgeBand getAgeBand() { return ageBand; }
        @com.fasterxml.jackson.annotation.JsonSetter("ageBand")
        public void setAgeBand(AgeBand value) { this.ageBand = value; providedFields.add("ageBand"); }
        private String regionSido;
        public String getRegionSido() { return regionSido; }
        @com.fasterxml.jackson.annotation.JsonSetter("regionSido")
        public void setRegionSido(String value) { this.regionSido = value; providedFields.add("regionSido"); }
        private String regionSigungu;
        public String getRegionSigungu() { return regionSigungu; }
        @com.fasterxml.jackson.annotation.JsonSetter("regionSigungu")
        public void setRegionSigungu(String value) { this.regionSigungu = value; providedFields.add("regionSigungu"); }
        @Size(max = 5) @Valid private List<@Valid Region> preferredRegions;
        public List<Region> getPreferredRegions() { return preferredRegions; }
        @com.fasterxml.jackson.annotation.JsonSetter("preferredRegions")
        public void setPreferredRegions(List<Region> value) { this.preferredRegions = value; providedFields.add("preferredRegions"); }
        private HouseholdType householdType;
        public HouseholdType getHouseholdType() { return householdType; }
        @com.fasterxml.jackson.annotation.JsonSetter("householdType")
        public void setHouseholdType(HouseholdType value) { this.householdType = value; providedFields.add("householdType"); }
        @Positive private Integer householdSize;
        public Integer getHouseholdSize() { return householdSize; }
        @com.fasterxml.jackson.annotation.JsonSetter("householdSize")
        public void setHouseholdSize(Integer value) { this.householdSize = value; providedFields.add("householdSize"); }
        private IncomeBand incomeBand;
        public IncomeBand getIncomeBand() { return incomeBand; }
        @com.fasterxml.jackson.annotation.JsonSetter("incomeBand")
        public void setIncomeBand(IncomeBand value) { this.incomeBand = value; providedFields.add("incomeBand"); }
        private Boolean isHomeless;
        public Boolean getIsHomeless() { return isHomeless; }
        @com.fasterxml.jackson.annotation.JsonSetter("isHomeless")
        public void setIsHomeless(Boolean value) { this.isHomeless = value; providedFields.add("isHomeless"); }
    }
}
