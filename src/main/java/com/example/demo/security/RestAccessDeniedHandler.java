package com.example.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * 已经登录，但角色不够（例如普通用户访问 /api/admin/**）时走这里。
 * HTTP 403 = 我知道你是谁，但不许你做这件事。
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(RestAccessDeniedHandler.class);

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        log.warn("权限不足 {} {}: {}", request.getMethod(), request.getRequestURI(),
                accessDeniedException.getMessage());
        RestAuthenticationEntryPoint.writeJson(response, HttpServletResponse.SC_FORBIDDEN, "没有访问该资源的权限");
    }
}
