package com.example.demo.api;

import com.example.demo.common.ApiResponse;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用来验证 JWT 是否生效的示例接口，正式业务可以删掉。 */
@RestController
@RequestMapping("/api")
public class DemoController {

    /** 公开接口，无需登录。 */
    @GetMapping("/hello-world")
    public ApiResponse<String> helloWorld() {
        return ApiResponse.ok("Hello World");
    }

    /** 任意登录用户都能访问。 */
    @GetMapping("/hello")
    public ApiResponse<Map<String, String>> hello(Authentication authentication) {
        return ApiResponse.ok(Map.of(
                "message", "Hello, " + authentication.getName(),
                "hint", "这个接口需要携带有效 JWT"));
    }

    /** 仅 ROLE_ADMIN 可访问，对应 SecurityConfig 里的 /api/admin/**。 */
    @GetMapping("/admin/ping")
    public ApiResponse<String> adminPing() {
        return ApiResponse.ok("pong");
    }
}
