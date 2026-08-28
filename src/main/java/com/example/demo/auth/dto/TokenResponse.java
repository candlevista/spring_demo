package com.example.demo.auth.dto;

import java.util.List;

/**
 * 登录/注册成功后返回给前端的数据。
 *
 * @param token     JWT 字符串，前端要存起来
 * @param tokenType 固定 Bearer，请求头写成 Authorization: Bearer &lt;token&gt;
 * @param expiresIn 多少秒后过期
 */
public record TokenResponse(
        String token,
        String tokenType,
        long expiresIn,
        String username,
        List<String> roles) {
}
