package com.youthhousing.config;

import java.sql.SQLException;
import org.apache.ibatis.mapping.DatabaseIdProvider;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** TiDB 전문검색 방언과 기존 V404 인덱스의 선행 복제본을 설정한다. */
@Configuration
@Profile("tidb")
public class TidbConfig {
    @Bean
    DatabaseIdProvider tidbDatabaseIdProvider() {
        return dataSource -> "tidb";
    }

    @Bean
    Callback tidbFulltextReplica() {
        return new Callback() {
            @Override
            public boolean supports(Event event, Context context) {
                return event == Event.BEFORE_EACH_MIGRATE
                    && context.getMigrationInfo() != null
                    && "404".equals(context.getMigrationInfo().getVersion().toString());
            }

            @Override
            public boolean canHandleInTransaction(Event event, Context context) {
                return false;
            }

            @Override
            public void handle(Event event, Context context) {
                try (var statement = context.getConnection().createStatement()) {
                    statement.execute("ALTER TABLE source_chunk SET TIFLASH REPLICA 1");
                } catch (SQLException exception) {
                    throw new IllegalStateException("TiDB 전문검색 복제본 준비 실패", exception);
                }
            }

            @Override
            public String getCallbackName() {
                return "tidb-fulltext-replica";
            }
        };
    }
}
