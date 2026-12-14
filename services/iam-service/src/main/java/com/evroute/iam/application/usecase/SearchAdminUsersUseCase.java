package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.SearchAdminUsersQuery;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.UserAccount;

public interface SearchAdminUsersUseCase {

    PageResult<UserAccount> execute(SearchAdminUsersQuery query);
}
