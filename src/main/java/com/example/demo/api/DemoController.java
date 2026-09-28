package com.example.demo.api;

import com.example.demo.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用来验证 JWT 是否生效的示例接口，正式业务可以删掉。 */
@Tag(name = "演示", description = "公开 / 登录 / 管理员权限示例")
@RestController
@RequestMapping("/api")
public class DemoController {

    /** 公开接口，无需登录。 */
    @Operation(summary = "公开 Hello", description = "无需登录")
    @SecurityRequirements
    @GetMapping("/hello-world")
    public ApiResponse<String> helloWorld() {
        return ApiResponse.ok("Hello 杰哥");
    }

    /** 任意登录用户都能访问。 */
    @Operation(summary = "需登录 Hello", description = "任意有效 JWT")
    @GetMapping("/hello")
    public ApiResponse<Map<String, String>> hello(Authentication authentication) {
        return ApiResponse.ok(Map.of(
                "message", "Hello, " + authentication.getName(),
                "hint", "这个接口需要携带有效 JWT"));
    }

    /** 仅 ROLE_ADMIN 可访问，对应 SecurityConfig 里的 /api/admin/**。 */
    @Operation(summary = "管理员 Ping", description = "需要 ROLE_ADMIN")
    @GetMapping("/admin/ping")
    public ApiResponse<String> adminPing() {
        return ApiResponse.ok("pong");
    }
}
