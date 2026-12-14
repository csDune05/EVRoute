package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.usecase.SearchAdminUsersUseCase;
import com.evroute.iam.application.usecase.UpdateAdminUserRoleUseCase;
import com.evroute.iam.application.usecase.UpdateAdminUserStatusUseCase;
import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.common.model.PageMetadata;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.infrastructure.config.TraceIdFilter;
import com.evroute.iam.presentation.rest.mapper.AdminUserParamParser;
import com.evroute.iam.presentation.rest.mapper.AuthRestMapper;
import com.evroute.iam.presentation.rest.mapper.PersonalResourcesRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminUserController.class)
@Import({
        AuthRestMapper.class,
        PersonalResourcesRestMapper.class,
        AdminUserParamParser.class,
        RequestActorResolver.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class AdminUserControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchAdminUsersUseCase searchAdminUsersUseCase;

    @MockitoBean
    private UpdateAdminUserStatusUseCase updateAdminUserStatusUseCase;

    @MockitoBean
    private UpdateAdminUserRoleUseCase updateAdminUserRoleUseCase;

    @Test
    void listUsers_shouldEnforceAdminRoleAndAggregateValidationErrors() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        UUID userId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/admin/users")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        UUID adminId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("role", "SUPERUSER")
                        .param("status", "UNKNOWN")
                        .param("page", "0")
                        .param("size", "500")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, adminId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.ADMIN.name()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors.length()").value(4));

        UserAccount item = new UserAccount(
                userId,
                "driver@evroute.vn",
                "$2a$10$hash",
                "Nguyễn Văn A",
                null,
                UserRole.USER,
                UserStatus.ACTIVE,
                null,
                NOW,
                NOW
        );
        when(searchAdminUsersUseCase.execute(any()))
                .thenReturn(new PageResult<>(List.of(item), PageMetadata.of(1, 20, 1)));

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, adminId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.ADMIN.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value("driver@evroute.vn"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void updateStatus_shouldReturn409WhenAdminAttemptsSelfLock() throws Exception {
        UUID adminId = UUID.randomUUID();
        when(updateAdminUserStatusUseCase.execute(any()))
                .thenThrow(new DomainException(IamErrorCode.CANNOT_MODIFY_SELF));

        mockMvc.perform(patch("/api/v1/admin/users/" + adminId + "/status")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, adminId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.ADMIN.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "LOCKED"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_MODIFY_SELF"));
    }
}
