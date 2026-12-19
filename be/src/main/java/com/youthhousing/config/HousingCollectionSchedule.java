package com.youthhousing.config;

import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import java.util.LinkedHashSet;

import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housingsupport.persistence.SupportCollectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.YearMonth;
import java.util.List;

/** 외부 수집은 명시적으로 활성화한 인스턴스 한 대에서 실행합니다. */
@Configuration
@EnableScheduling
@Profile("!api-contract")
@ConditionalOnProperty(name = "housing.collection.enabled", havingValue = "true")
public class HousingCollectionSchedule {
    private static final Logger log = LoggerFactory.getLogger(HousingCollectionSchedule.class);
    private final RentCollectionService rents;
    private final HousingMapper mapper;
    private final SupportCollectionService support;
    private final String districts;
    private final int months;

    public HousingCollectionSchedule(RentCollectionService rents, SupportCollectionService support,
        HousingMapper mapper,
        @Value("${housing.collection.districts:11620}") String districts,
        @Value("${housing.collection.months:12}") int months) {
        if (months < 1 || months > 24 || !districts.matches("[0-9]{5}(,[0-9]{5}){0,24}")) {
            throw new IllegalArgumentException("수집 지역·기간 설정을 확인하세요.");
        }
        this.rents = rents;
        this.mapper = mapper;
        this.support = support;
        this.districts = districts;
        this.months = months;
    }

    @Scheduled(initialDelayString = "${housing.collection.initial-delay:5000}",
        fixedDelayString = "${housing.collection.interval:21600000}")
    public void collect() {
        int total = 0, failed = 0;
        var targets = new LinkedHashSet<>(List.of(districts.split(",")));
        mapper.collectionDistricts().stream().filter(code -> code != null && code.matches("[0-9]{5}"))
            .forEach(targets::add);
        for (String sgg : targets.stream().limit(25).toList()) {
            for (var type : List.of(PropertyType.APARTMENT, PropertyType.OFFICETEL,
                PropertyType.MULTI_FAMILY, PropertyType.SINGLE_FAMILY)) {
                for (int offset = 0; offset < months; offset++) {
                    try {
                        total += rents.collect(sgg, type, YearMonth.now().minusMonths(offset));
                    } catch (RuntimeException unavailable) {
                        failed++;
                    }
                }
            }
        }
        log.info("Housing rent collection completed: records={}, failedBatches={}", total, failed);
        for (String source : List.of("NATIONAL", "LOCAL", "NOTICE")) {
            try {
                int count = source.equals("NOTICE") ? support.collectNotices()
                    : support.collectPolicies(source.equals("LOCAL"));
                log.info("Housing support collection completed: source={}, records={}", source, count);
            } catch (RuntimeException unavailable) {
                log.warn("Housing support collection incomplete: source={}", source);
            }
        }
    }
}
