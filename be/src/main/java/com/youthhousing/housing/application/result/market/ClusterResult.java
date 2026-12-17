package com.youthhousing.housing.application.result.market;

import com.youthhousing.housing.application.query.LeaseType;
import java.util.List;

public record ClusterResult(
    LeaseType leaseType,
    String areaBucket,
    int months,
    List<ClusterItem> items) {}
