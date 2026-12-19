package com.youthhousing.housingsupport.application;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housingsupport.api.policy.dto.request.ComparePolicyConditionsRequest;
import com.youthhousing.housingsupport.api.profile.dto.request.HousingProfileRequest;
import com.youthhousing.housingsupport.api.notice.dto.request.NoticeQuestionRequest;
import com.youthhousing.housingsupport.api.policy.dto.request.PolicyQuestionRequest;
import com.youthhousing.housingsupport.api.profile.dto.response.HousingProfileResponse;
import com.youthhousing.housingsupport.api.reference.dto.response.MedianIncomeResponse;
import com.youthhousing.housingsupport.api.notice.dto.response.NoticeAnswerResponse;
import com.youthhousing.housingsupport.api.notice.dto.response.NoticeDetailResponse;
import com.youthhousing.housingsupport.api.notice.dto.response.NoticeItem;
import com.youthhousing.housingsupport.api.common.dto.response.PageResponse;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyAnswerResponse;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyComparisonResponse;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyDetailResponse;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyItem;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyRecommendationsResponse;
import com.youthhousing.housingsupport.domain.AgeBand;
import com.youthhousing.housingsupport.domain.HouseholdType;
import com.youthhousing.housingsupport.domain.IncomeBand;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Feature 2 주거 지원 서비스입니다. 현재 api-contract 검토 단계이며 DB·추천·AI 연결 전에는 503을 반환합니다. */
@Service
@Profile("api-contract")
public class HousingSupportService {

    // Business methods
    public HousingProfileResponse getHousingProfile(Long userId) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public HousingProfileResponse saveHousingProfile(Long userId, HousingProfileRequest request) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public MedianIncomeResponse medianIncome(Integer year) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PolicyRecommendationsResponse recommendPolicies(
        AgeBand ageBand,
        String regionSido,
        String regionSigungu,
        HouseholdType householdType,
        Integer householdSize,
        IncomeBand incomeBand,
        Boolean isHomeless,
        String source,
        int page,
        int size) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PageResponse<PolicyItem> searchPolicies(
        String q,
        String regionSido,
        String regionSigungu,
        String source,
        String lifeTag,
        String themeTag,
        Boolean onlineOnly,
        int page,
        int size) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PolicyDetailResponse getPolicy(Long policyId, Long policyVersionId) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PolicyAnswerResponse policyQuestion(
        Long userId, Long policyId, String idempotencyKey, PolicyQuestionRequest request) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PageResponse<NoticeItem> listNotices(
        String noticeKind,
        String brtcCode,
        String signguCode,
        String statusName,
        String q,
        boolean groupByPblanc,
        int page,
        int size) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public NoticeDetailResponse getNotice(Long noticeId) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public NoticeAnswerResponse noticeQuestion(
        Long userId, Long noticeId, String idempotencyKey, NoticeQuestionRequest request) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    public PolicyComparisonResponse comparePolicies(ComparePolicyConditionsRequest request) {
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }
}
