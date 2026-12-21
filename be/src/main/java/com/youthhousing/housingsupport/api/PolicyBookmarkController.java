package com.youthhousing.housingsupport.api;

import com.youthhousing.common.api.ApiEnvelope;
import com.youthhousing.common.auth.AuthUserId;
import com.youthhousing.housingsupport.application.PolicyBookmarkService;
import com.youthhousing.housingsupport.api.common.dto.response.PageResponse;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyBookmarkStatus;
import com.youthhousing.housingsupport.api.policy.dto.response.SavedPolicy;
import com.youthhousing.housingsupport.api.policy.dto.request.SavePolicyBookmarkRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!api-contract")
@RequestMapping("/api/policies")
@Tag(name = "F12-HousingSupport")
public class PolicyBookmarkController {
    private final PolicyBookmarkService service;

    public PolicyBookmarkController(PolicyBookmarkService service) {
        this.service = service;
    }

    @GetMapping("/bookmarks")
    @Operation(summary = "내 관심 정책 목록")
    public ApiEnvelope<PageResponse<SavedPolicy>> list(@AuthUserId Long userId,
        @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiEnvelope.ok(service.list(userId, page, size));
    }

    @GetMapping("/{policyId}/bookmark")
    @Operation(summary = "내 관심 정책 저장 여부")
    public ApiEnvelope<PolicyBookmarkStatus> status(@AuthUserId Long userId,
        @PathVariable("policyId") @Positive long policyId) {
        return ApiEnvelope.ok(service.status(userId, policyId));
    }

    @PutMapping("/{policyId}/bookmark")
    @Operation(summary = "정책 버전 저장·갱신")
    public ApiEnvelope<PolicyBookmarkStatus> save(@AuthUserId Long userId,
        @PathVariable("policyId") @Positive long policyId,
        @RequestBody(required = false) @Valid SavePolicyBookmarkRequest request) {
        return ApiEnvelope.ok(service.save(userId, policyId, request == null ? null : request.policyVersionId()));
    }

    @DeleteMapping("/{policyId}/bookmark")
    @Operation(summary = "내 관심 정책 저장 해제")
    public ResponseEntity<Void> delete(@AuthUserId Long userId, @PathVariable("policyId") @Positive long policyId) {
        service.delete(userId, policyId);
        return ResponseEntity.noContent().build();
    }
}
