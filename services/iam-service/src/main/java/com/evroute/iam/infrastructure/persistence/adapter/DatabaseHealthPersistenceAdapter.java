package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.domain.port.out.DatabaseHealthPort;
import com.evroute.iam.infrastructure.persistence.query.DatabaseHealthQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseHealthPersistenceAdapter implements DatabaseHealthPort {

    private final DatabaseHealthQuery databaseHealthQuery;

    @Override
    public boolean isDatabaseReachable() {
        return databaseHealthQuery.ping();
    }
}
