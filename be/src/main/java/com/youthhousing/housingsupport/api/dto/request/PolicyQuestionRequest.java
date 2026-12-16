package com.youthhousing.housingsupport.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(name = "PolicyQuestionRequest")
public record PolicyQuestionRequest(
        @Positive Long policyVersionId, @NotBlank @Size(min = 2, max = 500) String userQuestion) {}
