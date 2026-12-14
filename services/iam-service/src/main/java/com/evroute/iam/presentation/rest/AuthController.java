package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.LoginCommand;
import com.evroute.iam.application.dto.LogoutCommand;
import com.evroute.iam.application.dto.RefreshSessionCommand;
import com.evroute.iam.application.dto.RegisterCommand;
import com.evroute.iam.application.usecase.LoginUserUseCase;
import com.evroute.iam.application.usecase.LogoutAllSessionsUseCase;
import com.evroute.iam.application.usecase.LogoutUseCase;
import com.evroute.iam.application.usecase.RefreshTokenUseCase;
import com.evroute.iam.application.usecase.RegisterUserUseCase;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.presentation.rest.dto.request.LoginRequest;
import com.evroute.iam.presentation.rest.dto.request.LogoutRequest;
import com.evroute.iam.presentation.rest.dto.request.RefreshTokenRequest;
import com.evroute.iam.presentation.rest.dto.request.RegisterRequest;
import com.evroute.iam.presentation.rest.dto.response.AuthResponse;
import com.evroute.iam.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.iam.presentation.rest.mapper.AuthRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Đăng ký tài khoản, đăng nhập JWT, xoay vòng refresh token và đăng xuất.")
public class AuthController {

    private static final int MAX_USER_AGENT_LENGTH = 255;

    private final RegisterUserUseCase registerUserUseCase;
    private final LoginUserUseCase loginUserUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final LogoutAllSessionsUseCase logoutAllSessionsUseCase;
    private final RequestActorResolver actorResolver;
    private final AuthRestMapper mapper;

    @Operation(summary = "Đăng ký tài khoản mới", description = "Tạo tài khoản vai trò USER và cấp ngay cặp Access/Refresh Token.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Đăng ký thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu không hợp lệ.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Email đã được đăng ký.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult result = registerUserUseCase.execute(new RegisterCommand(
                request.email(),
                request.password(),
                request.fullName(),
                request.phoneNumber(),
                extractUserAgent(httpRequest)
        ));

        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toAuthResponse(result));
    }

    @Operation(summary = "Đăng nhập", description = "Xác thực bằng email và mật khẩu để nhận Access Token JWT và Refresh Token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đăng nhập thành công."),
            @ApiResponse(
                    responseCode = "401",
                    description = "Email hoặc mật khẩu không đúng.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Tài khoản đang bị khóa.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult result = loginUserUseCase.execute(new LoginCommand(
                request.email(),
                request.password(),
                extractUserAgent(httpRequest)
        ));

        return mapper.toAuthResponse(result);
    }

    @Operation(summary = "Làm mới token (Rotation)", description = "Thu hồi refresh token cũ và cấp cặp Access/Refresh Token mới.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cấp mới token thành công."),
            @ApiResponse(
                    responseCode = "401",
                    description = "Refresh token không hợp lệ, đã hết hạn hoặc bị tái sử dụng.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping("/refresh")
    public AuthResponse refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthSessionResult result = refreshTokenUseCase.execute(new RefreshSessionCommand(
                request.refreshToken(),
                extractUserAgent(httpRequest)
        ));

        return mapper.toAuthResponse(result);
    }

    @Operation(summary = "Đăng xuất phiên hiện tại", description = "Thu hồi refresh token của thiết bị hiện tại.")
    @ApiResponse(responseCode = "204", description = "Đã thu hồi phiên đăng nhập.")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        logoutUseCase.execute(new LogoutCommand(request.refreshToken()));

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Đăng xuất mọi thiết bị", description = "Thu hồi toàn bộ refresh token đang hoạt động của tài khoản hiện tại.")
    @SecurityRequirement(name = "BearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Đã thu hồi toàn bộ phiên đăng nhập."),
            @ApiResponse(
                    responseCode = "401",
                    description = "Chưa đăng nhập.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(HttpServletRequest httpRequest) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        logoutAllSessionsUseCase.execute(actor.userId());

        return ResponseEntity.noContent().build();
    }

    private static String extractUserAgent(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String raw = request.getHeader(HttpHeaders.USER_AGENT);
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String trimmed = raw.trim();
        return trimmed.length() > MAX_USER_AGENT_LENGTH
                ? trimmed.substring(0, MAX_USER_AGENT_LENGTH)
                : trimmed;
    }
}
