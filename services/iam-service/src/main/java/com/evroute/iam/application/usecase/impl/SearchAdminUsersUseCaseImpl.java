package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.SearchAdminUsersQuery;
import com.evroute.iam.application.usecase.SearchAdminUsersUseCase;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AdminUserSearchCriteria;
import com.evroute.iam.domain.port.out.AdminUserQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchAdminUsersUseCaseImpl implements SearchAdminUsersUseCase {

    private final AdminUserQueryPort adminUserQueryPort;

    @Override
    @Transactional(readOnly = true)
    public PageResult<UserAccount> execute(SearchAdminUsersQuery query) {
        AdminUserSearchCriteria criteria = new AdminUserSearchCriteria(
                query.keyword(),
                query.role(),
                query.status(),
                query.page(),
                query.size()
        );

        return adminUserQueryPort.searchUsers(criteria);
    }
}
