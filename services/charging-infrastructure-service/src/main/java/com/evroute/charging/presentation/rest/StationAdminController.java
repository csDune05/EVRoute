package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.dto.UpdateStationAvailabilityCommand;
import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.application.dto.UploadStationImageCommand;
import com.evroute.charging.application.usecase.CreateStationUseCase;
import com.evroute.charging.application.usecase.DeactivateStationUseCase;
import com.evroute.charging.application.usecase.DeleteStationImageUseCase;
import com.evroute.charging.application.usecase.UpdateStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.UpdateStationUseCase;
import com.evroute.charging.application.usecase.UploadStationImageUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationImageUploadSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.dto.response.StationAvailabilityResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDetailResponse;
import com.evroute.charging.presentation.rest.dto.response.StationImageResponse;
import com.evroute.charging.presentation.rest.dto.request.StationWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.UpdateStationAvailabilityRequest;
import com.evroute.charging.presentation.rest.mapper.StationAdminRestMapper;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/stations")
@RequiredArgsConstructor
@Tag(
        name = "Station Administration",
        description = "API quản trị thêm mới, cập nhật hồ sơ và ngừng hoạt động mềm các trạm sạc/đổi pin."
)
public class StationAdminController {

    private static final String PUBLIC_STATION_BASE_PATH = "/api/v1/stations/";

    private final CreateStationUseCase createStationUseCase;
    private final UpdateStationUseCase updateStationUseCase;
    private final DeactivateStationUseCase deactivateStationUseCase;
    private final UpdateStationAvailabilityUseCase updateStationAvailabilityUseCase;
    private final UploadStationImageUseCase uploadStationImageUseCase;
    private final DeleteStationImageUseCase deleteStationImageUseCase;
    private final StationAdminRestMapper adminRestMapper;
    private final StationRestMapper stationRestMapper;

    @Operation(
            summary = "Thêm mới một trạm sạc hoặc trạm đổi pin",
            description = """
                    Tạo mới hoàn chỉnh trạm kèm giờ hoạt động, danh sách dịch vụ, năng lực sạc/đổi pin
                    và bảng giá tham khảo trong cùng một transaction. Trạm có `status = ACTIVE` bắt buộc
                    phải cung cấp `location`.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Đã tạo trạm thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu đầu vào không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy dữ liệu tham chiếu (nhà vận hành, khu vực, loại đầu nối, nguồn dữ liệu).",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Xung đột dữ liệu (ví dụ trùng cặp operatorId và serviceType).",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<StationDetailResponse> createStation(
            @Valid @RequestBody StationWriteRequest request
    ) {
        StationWriteSpec spec = adminRestMapper.toWriteSpec(request);
        StationDetail created = createStationUseCase.execute(new CreateStationCommand(spec));
        StationDetailResponse body = stationRestMapper.toStationDetailResponse(created);

        URI location = URI.create(PUBLIC_STATION_BASE_PATH + body.id());

        return ResponseEntity.created(location).body(body);
    }

    @Operation(
            summary = "Cập nhật toàn bộ hồ sơ của một trạm",
            description = """
                    Cập nhật thông tin chung, tọa độ, trạng thái, lịch hoạt động, dịch vụ, năng lực và
                    bảng giá của trạm trong một transaction nguyên tử (thay thế trọn gói các tập con).
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã cập nhật hồ sơ trạm thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu đầu vào hoặc stationId không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm hoặc dữ liệu tham chiếu.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Xung đột dữ liệu.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PutMapping("/{stationId}")
    public StationDetailResponse updateStation(
            @Parameter(description = "UUID của trạm cần cập nhật.")
            @PathVariable UUID stationId,
            @Valid @RequestBody StationWriteRequest request
    ) {
        StationWriteSpec spec = adminRestMapper.toWriteSpec(request);
        StationDetail updated = updateStationUseCase.execute(new UpdateStationCommand(stationId, spec));

        return stationRestMapper.toStationDetailResponse(updated);
    }

    @Operation(
            summary = "Ngừng hoạt động mềm một trạm (Soft Delete)",
            description = """
                    Chuyển trạng thái trạm sang `INACTIVE` thay vì xóa cứng để giữ toàn vẹn lịch sử.
                    Thao tác mang tính idempotent.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Đã chuyển trạm sang trạng thái INACTIVE."),
            @ApiResponse(
                    responseCode = "400",
                    description = "stationId không đúng định dạng UUID.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @DeleteMapping("/{stationId}")
    public ResponseEntity<Void> deactivateStation(
            @Parameter(description = "UUID của trạm cần ngừng hoạt động.")
            @PathVariable UUID stationId
    ) {
        deactivateStationUseCase.execute(stationId);

        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Cập nhật số lượng chỗ trống / pin sẵn sàng quan sát của trạm",
            description = """
                    Cập nhật nhanh số cổng sạc trống (`charging`) và/hoặc số pin đầy sẵn sàng (`batterySwap`)
                    cho một hoặc nhiều `capabilityId` thuộc trạm trong cùng một transaction.
                    Bảo đảm `0 <= available <= operational <= total`.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trạng thái khả dụng mới nhất của trạm."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu đầu vào hoặc ràng buộc số lượng không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm hoặc capabilityId không thuộc trạm này.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PatchMapping("/{stationId}/availability")
    public StationAvailabilityResponse updateStationAvailability(
            @Parameter(description = "UUID của trạm cần cập nhật trạng thái khả dụng.")
            @PathVariable UUID stationId,
            @Valid @RequestBody UpdateStationAvailabilityRequest request
    ) {
        StationAvailabilityPatchSpec patch = adminRestMapper.toAvailabilityPatchSpec(request);
        StationAvailability updated = updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(stationId, patch)
        );

        return stationRestMapper.toStationAvailabilityResponse(updated);
    }

    @Operation(
            summary = "Tải lên ảnh đại diện cho trạm (lưu trên MinIO)",
            description = """
                    Tải tệp ảnh (JPEG, PNG hoặc WEBP, tối đa 5 MB) lên MinIO bucket của hệ thống và tự động
                    cập nhật `stations.image_url` sang đường dẫn công khai qua API Gateway (`/media/...`).
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã tải ảnh lên MinIO và cập nhật đường dẫn thành công."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tệp ảnh rỗng, sai định dạng hoặc vượt quá 5 MB.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Dịch vụ lưu trữ MinIO tạm thời không khả dụng.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping(value = "/{stationId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StationImageResponse uploadStationImage(
            @Parameter(description = "UUID của trạm cần cập nhật ảnh.")
            @PathVariable UUID stationId,
            @Parameter(description = "Tệp ảnh (JPEG, PNG, WEBP, tối đa 5 MB).")
            @RequestParam("file") MultipartFile file
    ) {
        byte[] content = readMultipartBytes(file);
        StationImageUploadSpec spec = StationImageUploadSpec.of(content, file.getContentType());
        StationImageSnapshot saved = uploadStationImageUseCase.execute(
                new UploadStationImageCommand(stationId, spec)
        );

        return new StationImageResponse(saved.stationId(), saved.imageUrl());
    }

    @Operation(
            summary = "Xóa ảnh đại diện của trạm",
            description = "Đặt `stations.image_url = null` và xóa object tương ứng trên MinIO nếu ảnh do hệ thống quản lý."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Đã xóa ảnh trạm."),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @DeleteMapping("/{stationId}/image")
    public ResponseEntity<Void> deleteStationImage(
            @Parameter(description = "UUID của trạm cần xóa ảnh.")
            @PathVariable UUID stationId
    ) {
        deleteStationImageUseCase.execute(stationId);

        return ResponseEntity.noContent().build();
    }

    private static byte[] readMultipartBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw DomainException.invalidField("file", "tệp ảnh không được để trống");
        }

        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw DomainException.invalidField("file", "không thể đọc nội dung tệp ảnh tải lên");
        }
    }
}
