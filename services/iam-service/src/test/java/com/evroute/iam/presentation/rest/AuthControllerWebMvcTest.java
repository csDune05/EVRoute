package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.usecase.LoginUserUseCase;
import com.evroute.iam.application.usecase.LogoutAllSessionsUseCase;
import com.evroute.iam.application.usecase.LogoutUseCase;
import com.evroute.iam.application.usecase.RefreshTokenUseCase;
import com.evroute.iam.application.usecase.RegisterUserUseCase;
import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({AuthRestMapper.class, RequestActorResolver.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class AuthControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegisterUserUseCase registerUserUseCase;

    @MockitoBean
    private LoginUserUseCase loginUserUseCase;

    @MockitoBean
    private RefreshTokenUseCase refreshTokenUseCase;

    @MockitoBean
    private LogoutUseCase logoutUseCase;

    @MockitoBean
    private LogoutAllSessionsUseCase logoutAllSessionsUseCase;

    @Test
    void register_shouldReturn201AndHandleConflict() throws Exception {
        UUID userId = UUID.randomUUID();
        UserAccount user = new UserAccount(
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
        when(registerUserUseCase.execute(any())).thenReturn(
                new AuthSessionResult("Bearer", "jwt-token", "refresh-token-123456", 1800L, user)
        );

        String body = """
                {
                  "email": "driver@evroute.vn",
                  "password": "Password123",
                  "fullName": "Nguyễn Văn A",
                  "phoneNumber": "0912345678"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.user.email").value("driver@evroute.vn"))
                .andExpect(jsonPath("$.user.role").value("USER"));

        when(registerUserUseCase.execute(any()))
                .thenThrow(new DomainException(IamErrorCode.EMAIL_ALREADY_EXISTS));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void login_shouldReturn401OnInvalidCredentials() throws Exception {
        when(loginUserUseCase.execute(any()))
                .thenThrow(new DomainException(IamErrorCode.INVALID_CREDENTIALS));

        String body = """
                {
                  "email": "driver@evroute.vn",
                  "password": "WrongPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void logoutAll_shouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout-all"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        UUID userId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/auth/logout-all")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isNoContent());

        verify(logoutAllSessionsUseCase).execute(userId);
    }
}
