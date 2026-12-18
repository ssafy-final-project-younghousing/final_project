package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.AutoFacts;
import com.youthhousing.lease.application.LeaseFactsForConsultation;

/** Feature 3 계약 값 → 상담의 자동 사실 */
final class LeaseFactsMapping {

    private LeaseFactsMapping() {
    }

    static AutoFacts toAutoFacts(LeaseFactsForConsultation lease) {
        return new AutoFacts(lease.leaseVersionId(), lease.deposit(), lease.remaining(), lease.startDate(),
                lease.endDate(), lease.moveInReportDate(), lease.fixedDate());
    }
}
