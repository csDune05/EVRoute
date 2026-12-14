package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.ChangePasswordCommand;
import com.evroute.iam.application.dto.UpdateProfileCommand;
import com.evroute.iam.application.usecase.ChangePasswordUseCase;
import com.evroute.iam.application.usecase.GetCurrentUserProfileUseCase;
import com.evroute.iam.application.usecase.UpdateCurrentUserProfileUseCase;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.presentation.rest.dto.request.ChangePasswordRequest;
import com.evroute.iam.presentation.rest.dto.request.UpdateProfileRequest;
import com.evroute.iam.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.iam.presentation.rest.dto.response.UserProfileResponse;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "User Profile", description = "Quản lý hồ sơ cá nhân và mật khẩu của người dùng đã đăng nhập.")
public class UserProfileController {

    private final GetCurrentUserProfileUseCase getCurrentUserProfileUseCase;
    private final UpdateCurrentUserProfileUseCase updateCurrentUserProfileUseCase;
    private final ChangePasswordUseCase changePasswordUseCase;
    private final RequestActorResolver actorResolver;
    private final AuthRestMapper mapper;

    @Operation(summary = "Lấy thông tin tài khoản hiện tại")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Thành công."),
            @ApiResponse(
                    responseCode = "401",
                    description = "Yêu cầu đăng nhập.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @GetMapping
    public UserProfileResponse getMyProfile(HttpServletRequest httpRequest) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        UserAccount account = getCurrentUserProfileUseCase.execute(actor.userId());

        return mapper.toUserProfileResponse(account);
    }

    @Operation(summary = "Cập nhật họ tên và số điện thoại")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cập nhật thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu không hợp lệ.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Yêu cầu đăng nhập.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PatchMapping
    public UserProfileResponse updateMyProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        UserAccount updated = updateCurrentUserProfileUseCase.execute(new UpdateProfileCommand(
                actor.userId(),
                request.fullName(),
                request.phoneNumber()
        ));

        return mapper.toUserProfileResponse(updated);
    }

    @Operation(summary = "Đổi mật khẩu", description = "Xác minh mật khẩu hiện tại, lưu mật khẩu mới và thu hồi toàn bộ refresh token cũ.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Đổi mật khẩu thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Mật khẩu hiện tại không đúng hoặc mật khẩu mới không đạt chuẩn.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Yêu cầu đăng nhập.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        changePasswordUseCase.execute(new ChangePasswordCommand(
                actor.userId(),
                request.currentPassword(),
                request.newPassword()
        ));

        return ResponseEntity.noContent().build();
    }
}
