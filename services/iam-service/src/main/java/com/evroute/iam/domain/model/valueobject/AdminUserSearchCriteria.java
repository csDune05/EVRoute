package com.evroute.iam.domain.model.valueobject;

import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;

public record AdminUserSearchCriteria(
        String keyword,
        UserRole role,
        UserStatus status,
        int page,
        int size
) {

    public AdminUserSearchCriteria {
        keyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        if (page < 1) {
            throw DomainException.invalidField("page", "số trang phải lớn hơn hoặc bằng 1");
        }
        if (size < 1 || size > IamDefaults.MAX_PAGE_SIZE) {
            throw DomainException.invalidField(
                    "size",
                    "kích thước trang phải nằm trong khoảng 1 đến " + IamDefaults.MAX_PAGE_SIZE
            );
        }
    }

    public long offset() {
        return (long) (page - 1) * size;
    }
}
