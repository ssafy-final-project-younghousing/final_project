package com.youthhousing.housing.application.result.homecard;


public record HomeChanged(
    HomeItem card,
    boolean expenseStaleUpdated) {}
