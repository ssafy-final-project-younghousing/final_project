package com.youthhousing.lease.api.dto;

import com.youthhousing.lease.port.HomeCardRef;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "HomeCardSummary",
        description = "계약이 연결된 집 카드의 현재 요약. 서버가 HomeCardQueryPort로 조회하며 DB에 따로 저장하지 않습니다.",
        requiredProperties = {"homeCardId", "cardLabel", "addressText", "offeredDeposit", "deleted"})
public record HomeCardSummary(
        @Schema(example = "1") long homeCardId,
        @Schema(description = "사용자가 붙인 집 이름 (NULL 가능). 없으면 fe는 addressText를 표시합니다.",
                types = {"string", "null"}, example = "대전 서구 ○○빌라")
        String cardLabel,
        @Schema(example = "대전광역시 서구 ○○로 12") String addressText,
        @Schema(description = "집 카드의 제시 보증금 (원, 만원 ×10,000). 계약 보증금과 다른 값입니다 (DEC-25).", example = "50000000")
        long offeredDeposit,
        @Schema(description = "집 카드가 삭제되었으면 true. fe는 '삭제된 집'으로 표시합니다.") boolean deleted) {

    public static HomeCardSummary from(HomeCardRef ref) {
        return new HomeCardSummary(ref.homeCardId(), ref.cardLabel(), ref.addressText(), ref.offeredDepositWon(), ref.deleted());
    }
}
