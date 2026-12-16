package com.youthhousing.housingsupport.api.dto.request;

import com.youthhousing.housingsupport.api.dto.response.Region;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(name = "HousingProfileChangesRequest")
public final class HousingProfileChangesRequest {
    private final java.util.Set<String> providedFields = new java.util.HashSet<>();

    @com.fasterxml.jackson.annotation.JsonIgnore
    public java.util.Set<String> providedFields() {
        return java.util.Set.copyOf(providedFields);
    }

    private AgeBand ageBand;

    public AgeBand getAgeBand() {
        return ageBand;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("ageBand")
    public void setAgeBand(AgeBand value) {
        this.ageBand = value;
        providedFields.add("ageBand");
    }

    private String regionSido;

    public String getRegionSido() {
        return regionSido;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("regionSido")
    public void setRegionSido(String value) {
        this.regionSido = value;
        providedFields.add("regionSido");
    }

    private String regionSigungu;

    public String getRegionSigungu() {
        return regionSigungu;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("regionSigungu")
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

    @com.fasterxml.jackson.annotation.JsonSetter("preferredRegions")
    public void setPreferredRegions(List<Region> value) {
        this.preferredRegions = value;
        providedFields.add("preferredRegions");
    }

    private HouseholdType householdType;

    public HouseholdType getHouseholdType() {
        return householdType;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("householdType")
    public void setHouseholdType(HouseholdType value) {
        this.householdType = value;
        providedFields.add("householdType");
    }

    @Positive private Integer householdSize;

    public Integer getHouseholdSize() {
        return householdSize;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("householdSize")
    public void setHouseholdSize(Integer value) {
        this.householdSize = value;
        providedFields.add("householdSize");
    }

    private IncomeBand incomeBand;

    public IncomeBand getIncomeBand() {
        return incomeBand;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("incomeBand")
    public void setIncomeBand(IncomeBand value) {
        this.incomeBand = value;
        providedFields.add("incomeBand");
    }

    private Boolean isHomeless;

    public Boolean getIsHomeless() {
        return isHomeless;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("isHomeless")
    public void setIsHomeless(Boolean value) {
        this.isHomeless = value;
        providedFields.add("isHomeless");
    }
}
