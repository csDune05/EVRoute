package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.SearchAdminUsersQuery;
import com.evroute.iam.application.dto.UpdateUserRoleCommand;
import com.evroute.iam.application.dto.UpdateUserStatusCommand;
import com.evroute.iam.application.usecase.SearchAdminUsersUseCase;
import com.evroute.iam.application.usecase.UpdateAdminUserRoleUseCase;
import com.evroute.iam.application.usecase.UpdateAdminUserStatusUseCase;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.presentation.rest.dto.request.UpdateUserRoleRequest;
import com.evroute.iam.presentation.rest.dto.request.UpdateUserStatusRequest;
import com.evroute.iam.presentation.rest.dto.response.AdminUserPageResponse;
import com.evroute.iam.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.iam.presentation.rest.dto.response.UserProfileResponse;
import com.evroute.iam.presentation.rest.mapper.AdminUserParamParser;
import com.evroute.iam.presentation.rest.mapper.AuthRestMapper;
import com.evroute.iam.presentation.rest.mapper.PersonalResourcesRestMapper;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Admin Users", description = "Quản trị danh sách tài khoản, khóa/mở khóa và phân quyền (chỉ ADMIN).")
public class AdminUserController {

    private final SearchAdminUsersUseCase searchAdminUsersUseCase;
    private final UpdateAdminUserStatusUseCase updateAdminUserStatusUseCase;
    private final UpdateAdminUserRoleUseCase updateAdminUserRoleUseCase;
    private final RequestActorResolver actorResolver;
    private final AdminUserParamParser paramParser;
    private final AuthRestMapper authRestMapper;
    private final PersonalResourcesRestMapper resourcesRestMapper;

    @Operation(summary = "Tìm kiếm & phân trang tài khoản người dùng")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách phân trang người dùng."),
            @ApiResponse(
                    responseCode = "401",
                    description = "Chưa đăng nhập.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Không có quyền quản trị viên.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @GetMapping
    public AdminUserPageResponse listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            HttpServletRequest httpRequest
    ) {
        actorResolver.requireAdmin(httpRequest);
        SearchAdminUsersQuery query = paramParser.parse(keyword, role, status, page, size);
        PageResult<UserAccount> result = searchAdminUsersUseCase.execute(query);

        return resourcesRestMapper.toAdminUserPageResponse(result);
    }

    @Operation(summary = "Khóa hoặc mở khóa tài khoản người dùng")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã cập nhật trạng thái tài khoản."),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy tài khoản.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Quản trị viên không thể tự khóa chính mình.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PatchMapping("/{userId}/status")
    public UserProfileResponse updateUserStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserStatusRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAdmin(httpRequest);
        UserAccount updated = updateAdminUserStatusUseCase.execute(
                new UpdateUserStatusCommand(actor.userId(), userId, request.status())
        );

        return authRestMapper.toUserProfileResponse(updated);
    }

    @Operation(summary = "Thay đổi vai trò người dùng (USER / ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã cập nhật vai trò tài khoản."),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy tài khoản.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Quản trị viên không thể tự hạ quyền chính mình.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PatchMapping("/{userId}/role")
    public UserProfileResponse updateUserRole(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRoleRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAdmin(httpRequest);
        UserAccount updated = updateAdminUserRoleUseCase.execute(
                new UpdateUserRoleCommand(actor.userId(), userId, request.role())
        );

        return authRestMapper.toUserProfileResponse(updated);
    }
}
