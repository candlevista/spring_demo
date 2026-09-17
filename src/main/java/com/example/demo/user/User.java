package com.example.demo.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 对应数据库 users 表。
 * password 存的是 BCrypt 密文；role 形如 ROLE_USER / ROLE_ADMIN，给 Spring Security 做权限判断。
 * <p>
 * {@code @Data} 自动生成 getter / setter；MyBatis 映射还需要无参构造 {@code @NoArgsConstructor}。
 */
@Data
@NoArgsConstructor
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String role;

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }
}
