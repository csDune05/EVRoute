package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Danh sách phân trang người dùng dành cho quản trị viên.")
public record AdminUserPageResponse(
        List<UserProfileResponse> items,
        PageMetadataResponse page
) {
}
