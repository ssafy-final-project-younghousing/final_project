package com.youthhousing.integration.lease;

import com.youthhousing.housing.adapter.out.persistence.HomeCardRow;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.port.in.homecard.command.CreateHomeCardCommand;
import com.youthhousing.lease.port.HomeCardQueryPort;
import com.youthhousing.lease.port.HomeCardRef;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

/** 동료의 계약 도메인을 수정하지 않고 실제 집 카드 소유권 조회를 연결합니다. */
@Component
@Primary
@Profile("!api-contract")
public class PersistentHomeCardQueryAdapter implements HomeCardQueryPort {
    private final HousingMapper mapper;
    private final JsonMapper json;

    public PersistentHomeCardQueryAdapter(HousingMapper mapper, JsonMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    public Optional<HomeCardRef> findByIdForOwner(long homeCardId, long userId) {
        return Optional.ofNullable(mapper.leaseHome(homeCardId, userId)).map(this::reference);
    }

    public List<HomeCardRef> findAllByOwner(long userId) {
        return mapper.leaseHomes(userId).stream().map(this::reference).toList();
    }

    private HomeCardRef reference(HomeCardRow row) {
        var card = json.readValue(row.payload(), CreateHomeCardCommand.class);
        return new HomeCardRef(
                row.id(),
                row.userId(),
                card.cardLabel(),
                card.addressText(),
                Math.toIntExact(card.depositManwon()),
                row.deletedAt());
    }
}
