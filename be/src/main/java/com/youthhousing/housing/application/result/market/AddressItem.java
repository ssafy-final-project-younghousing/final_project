package com.youthhousing.housing.application.result.market;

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
        boolean isDetailedParcel) {}
