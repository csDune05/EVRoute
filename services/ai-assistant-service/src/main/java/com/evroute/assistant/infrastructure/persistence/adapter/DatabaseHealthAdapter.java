package com.evroute.assistant.infrastructure.persistence.adapter;

import com.evroute.assistant.domain.port.out.DatabaseHealthPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseHealthAdapter implements DatabaseHealthPort {

    private static final String HEALTH_CHECK_SQL = "SELECT 1";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean isDatabaseReachable() {
        try {
            Integer result = jdbcTemplate.queryForObject(HEALTH_CHECK_SQL, Integer.class);

            return result != null && result == 1;
        } catch (Exception ex) {
            log.warn("Assistant database health check failed: {}", ex.getMessage());

            return false;
        }
    }
}
