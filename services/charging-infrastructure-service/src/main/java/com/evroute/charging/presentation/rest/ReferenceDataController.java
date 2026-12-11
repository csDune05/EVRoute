package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.application.usecase.ListAdministrativeAreasUseCase;
import com.evroute.charging.application.usecase.ListConnectorTypesUseCase;
import com.evroute.charging.application.usecase.ListOperatorsUseCase;
import com.evroute.charging.presentation.rest.dto.response.AdministrativeAreaResponse;
import com.evroute.charging.presentation.rest.dto.response.ConnectorTypeResponse;
import com.evroute.charging.presentation.rest.dto.response.OperatorResponse;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Reference Data", description = "Danh mục dùng cho bộ lọc: nhà vận hành, chuẩn đầu nối, khu vực hành chính.")
public class ReferenceDataController {

    private final ListOperatorsUseCase listOperatorsUseCase;
    private final ListConnectorTypesUseCase listConnectorTypesUseCase;
    private final ListAdministrativeAreasUseCase listAdministrativeAreasUseCase;
    private final ReferenceDataRestMapper mapper;

    @Operation(
            summary = "Lấy danh sách nhà vận hành",
            description = "Trả danh sách nhà vận hành sắp xếp theo tên; hỗ trợ lọc tiền tố không phân biệt hoa thường."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách nhà vận hành."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số `q` rỗng hoặc vượt quá 100 ký tự.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/operators")
    public List<OperatorResponse> listOperators(
            @Parameter(description = "Tiền tố tên nhà vận hành (1..100 ký tự).", example = "Vin")
            @RequestParam(name = "q", required = false) String prefixQuery
    ) {
        return mapper.toOperatorResponses(
                listOperatorsUseCase.execute(new ListOperatorsQuery(prefixQuery))
        );
    }

    @Operation(
            summary = "Lấy danh sách chuẩn đầu nối",
            description = "Trả toàn bộ loại đầu nối sạc (CCS2, TYPE_2, ...) được sắp xếp theo tên hiển thị."
    )
    @ApiResponse(responseCode = "200", description = "Danh sách chuẩn đầu nối.")
    @GetMapping("/connector-types")
    public List<ConnectorTypeResponse> listConnectorTypes() {
        return mapper.toConnectorTypeResponses(listConnectorTypesUseCase.execute());
    }

    @Operation(
            summary = "Lấy danh sách khu vực hành chính",
            description = "Trả danh sách quận/huyện theo thành phố và trạng thái hoạt động."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách khu vực hành chính."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số `cityName` rỗng hoặc vượt quá 100 ký tự.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/administrative-areas")
    public List<AdministrativeAreaResponse> listAdministrativeAreas(
            @Parameter(description = "Tên thành phố đối sánh chính xác.", example = "Hà Nội")
            @RequestParam(name = "cityName", required = false) String cityName,
            @Parameter(description = "Chỉ lấy khu vực đang hoạt động (mặc định `true`).", example = "true")
            @RequestParam(name = "activeOnly", defaultValue = "true") boolean activeOnly
    ) {
        return mapper.toAdministrativeAreaResponses(
                listAdministrativeAreasUseCase.execute(
                        new ListAdministrativeAreasQuery(cityName, activeOnly)
                )
        );
    }
}
