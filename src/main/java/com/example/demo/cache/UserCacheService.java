package com.example.demo.cache;

import com.example.demo.auth.dto.UserInfoResponse;
import com.example.demo.config.RedisCacheProperties;
import com.example.demo.user.User;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * 把当前用户信息放进 Redis，减轻反复查 MySQL。
 * <p>
 * {@code @ConditionalOnBean}：没有 Redis 连接时这个 Bean 不会创建，登录注册照常走数据库。
 * Redis 连上了但读写失败时也只打日志，不抛给调用方。
 */
@Service
@ConditionalOnBean(StringRedisTemplate.class)
public class UserCacheService {

    private static final Logger log = LoggerFactory.getLogger(UserCacheService.class);
    /** Redis key 形如 user:info:admin，和别的业务 key 隔开。 */
    private static final String KEY_PREFIX = "user:info:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RedisCacheProperties properties;

    public UserCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
            RedisCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void put(User user) {
        // 缓存里只放给前端看的字段，不要把密码写进 Redis。
        UserInfoResponse info = new UserInfoResponse(user.getId(), user.getUsername(), List.of(user.getRole()));
        try {
            redisTemplate.opsForValue().set(
                    key(user.getUsername()),
                    objectMapper.writeValueAsString(info),
                    properties.getUserCacheTtl());
        } catch (RuntimeException ex) {
            log.warn("写入 Redis 用户缓存失败: {}", ex.getMessage());
        }
    }

    public Optional<UserInfoResponse> get(String username) {
        try {
            String json = redisTemplate.opsForValue().get(key(username));
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, UserInfoResponse.class));
        } catch (Exception ex) {
            log.warn("读取 Redis 用户缓存失败: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    private String key(String username) {
        return KEY_PREFIX + username;
    }
}
