package com.example.demo.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表数据访问。
 * <p>
 * {@code insert / selectById} 等来自 {@link BaseMapper}，不用自己写。
 * {@code findByUsername / existsByUsername} 写在
 * {@code classpath:mapper/user/UserMapper.xml}，适合看 SQL 或写复杂查询。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
