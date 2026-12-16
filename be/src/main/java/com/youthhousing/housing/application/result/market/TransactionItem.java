package com.youthhousing.housing.application.result.market;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;

import java.math.BigDecimal;
import java.time.LocalDate;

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
        Long depositManwon,
        Long monthlyRentManwon,
        String contractType,
        String useRrRight) {}
