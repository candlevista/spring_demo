package com.example.demo.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger UI 文档配置。
 * <p>
 * UI：{@code /swagger-ui.html}；JSON：{@code /v3/api-docs}。
 * 页面右上角 Authorize 填入登录返回的 JWT（可带或不带 {@code Bearer } 前缀）。
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Spring Demo API",
                version = "0.0.1",
                description = "JWT 登录、商品与订单等演示接口。先调 /api/auth/login 拿 token，再 Authorize。"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER)
public class OpenApiConfig {
}
