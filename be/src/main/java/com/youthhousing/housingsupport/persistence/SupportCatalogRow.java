package com.youthhousing.housingsupport.persistence;

public record SupportCatalogRow(
    Long id,
    String kind,
    Long versionId,
    String title,
    String source,
    String regionSido,
    String regionSigungu,
    String listPayload,
    String detailPayload,
    String rulesPayload) {}
