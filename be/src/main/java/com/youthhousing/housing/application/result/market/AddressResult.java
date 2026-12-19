package com.youthhousing.housing.application.result.market;

import java.util.List;

public record AddressResult(
    List<AddressItem> items,
    boolean hasMore) {}
