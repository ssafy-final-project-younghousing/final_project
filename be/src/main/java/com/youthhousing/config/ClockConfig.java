package com.youthhousing.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** DB 시각(created_at 등)은 UTC로 저장한다. 테스트에서는 고정 Clock으로 바꿔 쓴다. */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
