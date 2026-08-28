package com.example.demo.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 用户表数据访问。继承 JpaRepository 后，save / findById 等方法不用自己写。
 * 方法名 findByUsername 会被 Spring Data 解析成 SQL：WHERE username = ?
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
