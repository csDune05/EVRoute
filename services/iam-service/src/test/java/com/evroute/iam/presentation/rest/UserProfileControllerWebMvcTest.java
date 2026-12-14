package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.usecase.ChangePasswordUseCase;
import com.evroute.iam.application.usecase.GetCurrentUserProfileUseCase;
import com.evroute.iam.application.usecase.UpdateCurrentUserProfileUseCase;
import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.infrastructure.config.TraceIdFilter;
import com.evroute.iam.presentation.rest.mapper.AuthRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserProfileController.class)
@Import({AuthRestMapper.class, RequestActorResolver.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class UserProfileControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-14T11:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetCurrentUserProfileUseCase getCurrentUserProfileUseCase;

    @MockitoBean
    private UpdateCurrentUserProfileUseCase updateCurrentUserProfileUseCase;

    @MockitoBean
    private ChangePasswordUseCase changePasswordUseCase;

    @Test
    void getMyProfile_shouldReturn401WithoutAuthAnd200WithIdentityHeaders() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        UUID userId = UUID.randomUUID();
        UserAccount account = new UserAccount(
                userId,
                "driver@evroute.vn",
                "$2a$10$hash",
                "Nguyễn Văn A",
                "0912345678",
                UserRole.USER,
                UserStatus.ACTIVE,
                NOW,
                NOW,
                NOW
        );
        when(getCurrentUserProfileUseCase.execute(userId)).thenReturn(account);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("driver@evroute.vn"))
                .andExpect(jsonPath("$.fullName").value("Nguyễn Văn A"));
    }

    @Test
    void updateProfileAndChangePassword_shouldValidateAndSucceed() throws Exception {
        UUID userId = UUID.randomUUID();
        UserAccount updated = new UserAccount(
                userId,
                "driver@evroute.vn",
                "$2a$10$hash",
                "Trần Thị B",
                "0988777666",
                UserRole.USER,
                UserStatus.ACTIVE,
                NOW,
                NOW,
                NOW
        );
        when(updateCurrentUserProfileUseCase.execute(any())).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/users/me")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Trần Thị B",
                                  "phoneNumber": "0988777666"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Trần Thị B"));

        mockMvc.perform(post("/api/v1/users/me/change-password")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "OldPassword1",
                                  "newPassword": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mockMvc.perform(post("/api/v1/users/me/change-password")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "OldPassword1",
                                  "newPassword": "NewStrongPassword2"
                                }
                                """))
                .andExpect(status().isNoContent());

        verify(changePasswordUseCase).execute(any());
    }
}
