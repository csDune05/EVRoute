package com.evroute.charging.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.util.List;

@Configuration
public class OpenApiConfig {

    // Required so springdoc resolves X-Forwarded-Prefix from API Gateway (/charging-infrastructure)
    // consistently in both Tomcat runtime and MockMvc tests.
    @Bean
    @SuppressWarnings("removal")
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }

    @Bean
    public OpenAPI chargingInfrastructureOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("EVRoute Charging Infrastructure API")
                        .version("1.1.0")
                        .description("""
                                API REST công khai và quản trị cho Charging Infrastructure service (EVRoute).

                                Hỗ trợ tìm kiếm văn bản tiếng Việt không dấu, lọc đa tiêu chí,
                                bản đồ marker gọn nhẹ, tìm trạm gần theo bán kính PostGIS,
                                chi tiết trạm, trạng thái khả dụng realtime, danh mục, thống kê/heatmap
                                và các API quản trị trạm (`/api/v1/admin/stations/**`).

                                Quy ước dữ liệu:
                                - Giá trị chưa biết được giữ là `null` (không chuyển thành 0).
                                - Trạng thái availability đã quá hạn TTL hoặc chưa có quan sát trả `UNKNOWN`.
                                - Mọi lỗi trả chuẩn RFC 9457 (`application/problem+json`) kèm `code` và `traceId`.
                                """)
                        .contact(new Contact().name("EVRoute Team"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/license/mit")))
                .servers(List.of(
                        new Server()
                                .url("/charging-infrastructure")
                                .description("Qua API Gateway (http://localhost:8080/charging-infrastructure)"),
                        new Server()
                                .url("/")
                                .description("Truy cập trực tiếp service (local dev http://localhost:5001)")
                ));
    }
}
