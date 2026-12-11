package com.evroute.routing.infrastructure.persistence.adapter;

import com.evroute.routing.domain.port.out.DatabaseHealthPort;
import com.evroute.routing.infrastructure.persistence.query.DatabaseHealthQuery;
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
