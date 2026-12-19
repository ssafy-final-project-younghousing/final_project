package com.youthhousing.housingsupport.api.notice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "NoticeQuestionRequest")
public record NoticeQuestionRequest(
    @NotBlank @Size(min = 2, max = 500) String userQuestion) {}
