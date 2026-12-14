package com.evroute.iam.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME_NAME = "BearerAuth";

    @Bean
    @SuppressWarnings("removal")
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }

    @Bean
    public OpenAPI iamServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("EVRoute IAM Service API")
                        .version("1.0.0")
                        .description("""
                                API REST cho Identity & Access Management Service (EVRoute).

                                Hỗ trợ đăng ký/đăng nhập JWT, xoay vòng Refresh Token an toàn, quản lý hồ sơ cá nhân,
                                hồ sơ xe EV cá nhân, danh sách trạm sạc yêu thích và quản trị người dùng dành cho ADMIN.
                                Mọi lỗi trả chuẩn RFC 9457 (`application/problem+json`) kèm `code` và `traceId`.
                                """)
                        .contact(new Contact().name("EVRoute Team"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/license/mit")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .servers(List.of(
                        new Server()
                                .url("/iam")
                                .description("Qua API Gateway (http://localhost:8080/iam)"),
                        new Server()
                                .url("/")
                                .description("Truy cập trực tiếp service (local dev http://localhost:5003)")
                ));
    }
}
