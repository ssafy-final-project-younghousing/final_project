package com.youthhousing.housing.application.port.in.homecard.command;

import com.youthhousing.housing.domain.HomeLeaseType;
import com.youthhousing.housing.domain.HomePropertyType;

import java.math.BigDecimal;

public record CreateHomeCardCommand(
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
        Long depositManwon,
        Long monthlyRentManwon,
        Long maintenanceFeeManwon,
        Long buildingLedgerId) {}
