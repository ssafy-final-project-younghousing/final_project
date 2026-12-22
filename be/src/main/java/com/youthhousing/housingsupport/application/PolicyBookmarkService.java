package com.youthhousing.housingsupport.application;

import com.youthhousing.housingsupport.persistence.PolicyBookmarkMapper;
import com.youthhousing.housingsupport.api.policy.dto.response.PolicyBookmarkStatus;
import com.youthhousing.housingsupport.api.policy.dto.response.SavedPolicy;
import com.youthhousing.housingsupport.api.common.dto.response.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!api-contract")
@Transactional(readOnly = true)
public class PolicyBookmarkService {
    private final PolicyBookmarkMapper mapper;
    private final HousingSupportService policies;

    public PolicyBookmarkService(PolicyBookmarkMapper mapper, HousingSupportService policies) {
        this.mapper = mapper;
        this.policies = policies;
    }

    public PolicyBookmarkStatus status(long userId, long policyId) {
        Long version = mapper.version(userId, policyId);
        return new PolicyBookmarkStatus(version != null, version);
    }

    @Transactional
    public PolicyBookmarkStatus save(long userId, long policyId, Long version) {
        var policy = policies.getPolicy(policyId, version);
        mapper.save(userId, policyId, policy.policyVersionId());
        return new PolicyBookmarkStatus(true, policy.policyVersionId());
    }

    @Transactional
    public void delete(long userId, long policyId) {
        mapper.delete(userId, policyId);
    }

    public PageResponse<SavedPolicy> list(long userId, int page, int size) {
        long total = mapper.count(userId);
        return new PageResponse<>(mapper.list(userId, size, (long) page * size), page, size,
            total, (long) (page + 1) * size < total);
    }
}
