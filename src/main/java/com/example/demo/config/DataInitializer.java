package com.example.demo.config;

import com.example.demo.user.search.UserSearchService;
import com.example.demo.user.User;
import com.example.demo.user.UserMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 应用启动后自动插入演示账号，避免你还要先调注册接口。
 * CommandLineRunner 会在 Spring 容器就绪后执行一次。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<UserSearchService> userSearchService;

    public DataInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder,
            ObjectProvider<UserSearchService> userSearchService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.userSearchService = userSearchService;
    }

    @Override
    public void run(String... args) {
        // 明文密码只在这里出现一次，入库的是 BCrypt 密文
        createIfAbsent("admin", "admin123", "ROLE_ADMIN");
        createIfAbsent("user", "user123", "ROLE_USER");
        // 把已有账号灌进 ES，方便启动后直接搜 admin / user。ES 没开就跳过。
        userSearchService.ifAvailable(search -> search.indexAll(userMapper.selectList(null)));
    }

    private void createIfAbsent(String username, String rawPassword, String role) {
        if (!userMapper.existsByUsername(username)) {
            userMapper.insert(new User(username, passwordEncoder.encode(rawPassword), role));
        }
    }
}
