package com.evroute.iam.presentation.rest.mapper;

import com.evroute.iam.application.dto.SearchAdminUsersQuery;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.common.error.FieldViolation;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class AdminUserParamParser {

    public SearchAdminUsersQuery parse(
            String keyword,
            String rawRole,
            String rawStatus,
            Integer rawPage,
            Integer rawSize
    ) {
        List<FieldViolation> violations = new ArrayList<>();

        UserRole role = parseRole(rawRole, violations);
        UserStatus status = parseStatus(rawStatus, violations);
        int page = parsePage(rawPage, violations);
        int size = parseSize(rawSize, violations);

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }

        return new SearchAdminUsersQuery(keyword, role, status, page, size);
    }

    private static UserRole parseRole(String rawRole, List<FieldViolation> violations) {
        if (rawRole == null || rawRole.isBlank()) {
            return null;
        }

        try {
            return UserRole.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            violations.add(new FieldViolation("role", "chỉ chấp nhận USER hoặc ADMIN"));
            return null;
        }
    }

    private static UserStatus parseStatus(String rawStatus, List<FieldViolation> violations) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return null;
        }

        try {
            return UserStatus.valueOf(rawStatus.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            violations.add(new FieldViolation("status", "chỉ chấp nhận ACTIVE hoặc LOCKED"));
            return null;
        }
    }

    private static int parsePage(Integer rawPage, List<FieldViolation> violations) {
        if (rawPage == null) {
            return IamDefaults.DEFAULT_PAGE_NUMBER;
        }
        if (rawPage < 1) {
            violations.add(new FieldViolation("page", "số trang phải lớn hơn hoặc bằng 1"));
            return IamDefaults.DEFAULT_PAGE_NUMBER;
        }

        return rawPage;
    }

    private static int parseSize(Integer rawSize, List<FieldViolation> violations) {
        if (rawSize == null) {
            return IamDefaults.DEFAULT_PAGE_SIZE;
        }
        if (rawSize < 1 || rawSize > IamDefaults.MAX_PAGE_SIZE) {
            violations.add(new FieldViolation(
                    "size",
                    "kích thước trang phải từ 1 đến " + IamDefaults.MAX_PAGE_SIZE
            ));
            return IamDefaults.DEFAULT_PAGE_SIZE;
        }

        return rawSize;
    }
}
