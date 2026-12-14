package com.evroute.iam.presentation.rest.mapper;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.presentation.rest.dto.response.AuthResponse;
import com.evroute.iam.presentation.rest.dto.response.UserProfileResponse;
import org.springframework.stereotype.Component;

@Component
public class AuthRestMapper {

    public UserProfileResponse toUserProfileResponse(UserAccount account) {
        return new UserProfileResponse(
                account.id(),
                account.email(),
                account.fullName(),
                account.phoneNumber(),
                account.role(),
                account.status(),
                account.lastLoginAt(),
                account.createdAt(),
                account.updatedAt()
        );
    }

    public AuthResponse toAuthResponse(AuthSessionResult result) {
        return new AuthResponse(
                result.tokenType(),
                result.accessToken(),
                result.refreshToken(),
                result.expiresInSeconds(),
                toUserProfileResponse(result.user())
        );
    }
}
