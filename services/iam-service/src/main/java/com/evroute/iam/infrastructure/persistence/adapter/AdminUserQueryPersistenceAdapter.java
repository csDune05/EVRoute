package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AdminUserSearchCriteria;
import com.evroute.iam.domain.port.out.AdminUserQueryPort;
import com.evroute.iam.infrastructure.persistence.query.AdminUserQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminUserQueryPersistenceAdapter implements AdminUserQueryPort {

    private final AdminUserQuery adminUserQuery;

    @Override
    public PageResult<UserAccount> searchUsers(AdminUserSearchCriteria criteria) {
        return adminUserQuery.search(criteria);
    }
}
