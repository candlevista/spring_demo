package com.example.demo.auth.dto;

import java.util.List;

/** 当前用户信息。故意不返回 password 字段。 */
public record UserInfoResponse(Long id, String username, List<String> roles) {
}
