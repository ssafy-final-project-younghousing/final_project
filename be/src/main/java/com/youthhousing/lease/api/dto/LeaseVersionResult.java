package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LeaseVersionResult", requiredProperties = {"leaseId", "leaseVersionId", "versionNo", "revision"})
public record LeaseVersionResult(
        @Schema(example = "7") long leaseId,
        @Schema(example = "11") long leaseVersionId,
        @Schema(example = "1") int versionNo,
        @Schema(description = "변경 후 revision", example = "0") int revision) {
}
