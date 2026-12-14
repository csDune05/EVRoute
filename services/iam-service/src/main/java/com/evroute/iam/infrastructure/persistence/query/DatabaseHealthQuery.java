package com.evroute.iam.infrastructure.persistence.query;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.EmptySqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DatabaseHealthQuery {

    private static final String HEALTH_CHECK_SQL = "SELECT 1";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public boolean ping() {
        try {
            Integer result = jdbcTemplate.queryForObject(
                    HEALTH_CHECK_SQL,
                    EmptySqlParameterSource.INSTANCE,
                    Integer.class
            );

            return Integer.valueOf(1).equals(result);
        } catch (Exception ex) {
            log.warn("IAM database health check failed: {}", ex.getMessage());
            return false;
        }
    }
}
