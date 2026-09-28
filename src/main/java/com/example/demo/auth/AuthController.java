package com.example.demo.auth;

import com.example.demo.auth.dto.LoginRequest;
import com.example.demo.auth.dto.RegisterRequest;
import com.example.demo.auth.dto.TokenResponse;
import com.example.demo.auth.dto.UserInfoResponse;
import com.example.demo.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录相关 HTTP 接口。Controller 只负责收请求、回 JSON，真正逻辑在 AuthService。
 */
@Tag(name = "认证", description = "注册、登录、当前用户")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** POST /api/auth/register ，@Valid 会触发 Login/RegisterRequest 上的校验注解。 */
    @Operation(summary = "注册", description = "注册成功后直接返回 JWT，无需再调登录")
    @SecurityRequirements
    @PostMapping("/register")
    public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("注册成功", authService.register(request));
    }

    /** POST /api/auth/login ，成功后把 token 交给前端保存。 */
    @Operation(summary = "登录", description = "演示账号 admin/admin123、user/user123。返回的 token 用于 Authorize")
    @SecurityRequirements
    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    /**
     * GET /api/auth/me。
     * Authentication 不用你自己从 Header 里拆 token，Security 验签成功后会自动注入。
     * getName() 就是签发 JWT 时写入的 subject（用户名）。
     */
    @Operation(summary = "当前用户", description = "需登录；优先读 Redis 用户缓存")
    @GetMapping("/me")
    public ApiResponse<UserInfoResponse> me(Authentication authentication) {
        return ApiResponse.ok(authService.currentUser(authentication.getName()));
    }
}
