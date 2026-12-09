package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.domain.port.out.DatabaseHealthPort;
import com.evroute.charging.infrastructure.persistence.query.DatabaseHealthQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseHealthAdapter implements DatabaseHealthPort {

    private final DatabaseHealthQuery databaseHealthQuery;

    @Override
    public boolean isDatabaseReachable() {
        return databaseHealthQuery.ping();
    }
}
