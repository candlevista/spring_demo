package com.example.demo.order;

import com.example.demo.config.RedisCacheProperties;
import com.example.demo.order.dto.OrderResponse;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * 订单详情编程式 Redis 缓存，对齐 {@link com.example.demo.user.UserCacheService}。
 * Redis 不可用时本 Bean 不创建；读写失败只打日志。
 */
@Service
@ConditionalOnBean(StringRedisTemplate.class)
public class OrderCacheService {

    private static final Logger log = LoggerFactory.getLogger(OrderCacheService.class);
    private static final String KEY_PREFIX = "order:detail:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    // 缓存时效，从 application.yml 中获取
    private final RedisCacheProperties properties;

    public OrderCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
            RedisCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void put(OrderResponse order) {
        try {
            redisTemplate.opsForValue().set(
                    key(order.id()),
                    objectMapper.writeValueAsString(order),
                    properties.getOrderCacheTtl());
        } catch (RuntimeException ex) {
            log.warn("写入 Redis 订单缓存失败: {}", ex.getMessage());
        }
    }

    public Optional<OrderResponse> get(Long id) {
        try {
            String json = redisTemplate.opsForValue().get(key(id));
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, OrderResponse.class));
        } catch (Exception ex) {
            log.warn("读取 Redis 订单缓存失败: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public void evict(Long id) {
        try {
            redisTemplate.delete(key(id));
        } catch (RuntimeException ex) {
            log.warn("删除 Redis 订单缓存失败: {}", ex.getMessage());
        }
    }

    private String key(Long id) {
        return KEY_PREFIX + id;
    }
}
