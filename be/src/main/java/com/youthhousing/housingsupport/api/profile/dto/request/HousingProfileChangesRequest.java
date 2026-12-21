package com.youthhousing.housingsupport.api.profile.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.youthhousing.housingsupport.api.profile.dto.response.Region;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Schema(name = "HousingProfileChangesRequest")
public final class HousingProfileChangesRequest {
    private final Set<String> providedFields = new HashSet<>();

    // Accessors
    @JsonIgnore
    public Set<String> providedFields() {
        return Set.copyOf(providedFields);
    }

    private AgeBand ageBand;

    public AgeBand getAgeBand() {
        return ageBand;
    }

    @JsonSetter("ageBand")
    public void setAgeBand(AgeBand value) {
        this.ageBand = value;
        providedFields.add("ageBand");
    }

    private String regionSido;

    public String getRegionSido() {
        return regionSido;
    }

    @JsonSetter("regionSido")
    public void setRegionSido(String value) {
        this.regionSido = value;
        providedFields.add("regionSido");
    }

    private String regionSigungu;

    public String getRegionSigungu() {
        return regionSigungu;
    }

    @JsonSetter("regionSigungu")
    public void setRegionSigungu(String value) {
        this.regionSigungu = value;
        providedFields.add("regionSigungu");
    }

    @Size(max = 5)
    @Valid
    private List<@Valid Region> preferredRegions;

    public List<Region> getPreferredRegions() {
        return preferredRegions;
    }

    @JsonSetter("preferredRegions")
    public void setPreferredRegions(List<Region> value) {
        this.preferredRegions = value;
        providedFields.add("preferredRegions");
    }

    private HouseholdType householdType;

    public HouseholdType getHouseholdType() {
        return householdType;
    }

    @JsonSetter("householdType")
    public void setHouseholdType(HouseholdType value) {
        this.householdType = value;
        providedFields.add("householdType");
    }

    @Positive private Integer householdSize;

    public Integer getHouseholdSize() {
        return householdSize;
    }

    @JsonSetter("householdSize")
    public void setHouseholdSize(Integer value) {
        this.householdSize = value;
        providedFields.add("householdSize");
    }

    private IncomeBand incomeBand;

    public IncomeBand getIncomeBand() {
        return incomeBand;
    }

    @JsonSetter("incomeBand")
    public void setIncomeBand(IncomeBand value) {
        this.incomeBand = value;
        providedFields.add("incomeBand");
    }

    private Boolean isHomeless;

    public Boolean getIsHomeless() {
        return isHomeless;
    }

    @JsonSetter("isHomeless")
    public void setIsHomeless(Boolean value) {
        this.isHomeless = value;
        providedFields.add("isHomeless");
    }
}
