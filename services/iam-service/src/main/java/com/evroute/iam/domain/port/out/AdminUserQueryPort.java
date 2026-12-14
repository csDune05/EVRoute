package com.evroute.iam.domain.port.out;

import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AdminUserSearchCriteria;

public interface AdminUserQueryPort {

    PageResult<UserAccount> searchUsers(AdminUserSearchCriteria criteria);
}
