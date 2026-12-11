package com.evroute.routing.infrastructure.persistence.query;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DatabaseHealthQuery {

    private static final String PING_SQL = "SELECT 1";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public boolean ping() {
        try {
            Integer result = jdbcTemplate.queryForObject(
                    PING_SQL,
                    new MapSqlParameterSource(),
                    Integer.class
            );

            return result != null && result == 1;
        } catch (Exception ex) {
            log.warn("Routing database health check failed", ex);
            return false;
        }
    }
}
