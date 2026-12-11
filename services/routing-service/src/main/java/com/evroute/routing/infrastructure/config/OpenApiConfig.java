package com.evroute.routing.infrastructure.config;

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

    // Required so springdoc resolves X-Forwarded-Prefix from API Gateway (/routing)
    // consistently in both Tomcat runtime and MockMvc tests.
    @Bean
    @SuppressWarnings("removal")
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }

    @Bean
    public OpenAPI routingServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("EVRoute Routing & EV Trip Planning API")
                        .version("1.0.0")
                        .description("""
                                API REST cho Routing Service (EVRoute) trên nền tảng PostgreSQL + PostGIS + pgRouting.

                                Hỗ trợ danh mục hồ sơ phương tiện (`CAR`, `MOTORCYCLE`), định tuyến điểm-tới-điểm
                                trên cụm liên thông chính, định tuyến tới trạm tối ưu đa tiêu chí có trọng số động,
                                và lập hành trình EV có tính pin từ Read-Model cục bộ đồng bộ qua Kafka.

                                Quy ước dữ liệu:
                                - Tọa độ dùng chuẩn WGS84 (`EPSG:4326`), GeoJSON `LineString` theo thứ tự `[longitude, latitude]`.
                                - Giá trị chưa biết giữ nguyên `null` / `UNKNOWN`, không chuyển thành 0.
                                - Mọi lỗi trả chuẩn RFC 9457 (`application/problem+json`) kèm `code` và `traceId`.
                                """)
                        .contact(new Contact().name("EVRoute Team"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/license/mit")))
                .servers(List.of(
                        new Server()
                                .url("/routing")
                                .description("Qua API Gateway (http://localhost:8080/routing)"),
                        new Server()
                                .url("/")
                                .description("Truy cập trực tiếp service (local dev http://localhost:5002)")
                ));
    }
}
