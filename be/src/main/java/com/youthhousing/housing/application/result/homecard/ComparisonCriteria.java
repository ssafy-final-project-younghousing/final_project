package com.youthhousing.housing.application.result.homecard;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;

import java.math.BigDecimal;

public record ComparisonCriteria(
        PropertyType propertyType,
        LeaseType leaseType,
        String areaBucket,
        String sggCode,
        String umdName,
        int months,
        BigDecimal areaM2,
        BigDecimal areaTolerancePct) {}
