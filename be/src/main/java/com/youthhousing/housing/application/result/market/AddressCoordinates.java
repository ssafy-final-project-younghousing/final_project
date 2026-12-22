package com.youthhousing.housing.application.result.market;

import java.math.BigDecimal;

/** 주소 공급자에게 확인한 실제 좌표입니다. */
public record AddressCoordinates(
    String addressText,
    BigDecimal latitude,
    BigDecimal longitude,
    String source,
    String precision) {}
