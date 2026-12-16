package com.youthhousing.housingsupport.api.dto.response;

public record PolicyResource(
        Long id,
        String resourceType,
        String title,
        String description,
        String resourceUrl,
        int displayOrder) {}
