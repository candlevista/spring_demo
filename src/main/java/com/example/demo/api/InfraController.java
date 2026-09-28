package com.example.demo.api;

import com.example.demo.common.ApiResponse;
import com.example.demo.common.BusinessException;
import com.example.demo.user.UserCacheService;
import com.example.demo.user.UserMapper;
import com.example.demo.user.search.UserDocument;
import com.example.demo.user.search.UserSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Redis / Elasticsearch 演示接口。
 * <p>
 * 用 {@link ObjectProvider} 是因为测试环境会排除这两套自动配置，
 * Bean 可能不存在；正式启动时 Redis/ES 没开也不会拖垮整个应用。
 */
@Tag(name = "基础设施", description = "Redis / Elasticsearch 连通与用户搜索演示")
@RestController
@RequestMapping("/api")
public class InfraController {

    /** Redis 字符串模板。测试环境或自动配置被排除时 getIfAvailable() 为 null。 */
    private final ObjectProvider<StringRedisTemplate> redisTemplate;
    private final ObjectProvider<ElasticsearchOperations> elasticsearchOperations;
    private final ObjectProvider<UserSearchService> userSearchService;
    private final ObjectProvider<UserCacheService> userCacheService;
    private final UserMapper userMapper;

    public InfraController(ObjectProvider<StringRedisTemplate> redisTemplate,
            ObjectProvider<ElasticsearchOperations> elasticsearchOperations,
            ObjectProvider<UserSearchService> userSearchService,
            ObjectProvider<UserCacheService> userCacheService,
            UserMapper userMapper) {
        this.redisTemplate = redisTemplate;
        this.elasticsearchOperations = elasticsearchOperations;
        this.userSearchService = userSearchService;
        this.userCacheService = userCacheService;
        this.userMapper = userMapper;
    }

    /** 写一条 key 再读回来，用来确认 Redis 通了。 */
    @Operation(summary = "Redis Ping", description = "写 demo:ping 再读回；无需登录")
    @SecurityRequirements
    @GetMapping("/redis/ping")
    public ApiResponse<Map<String, String>> redisPing() {
        StringRedisTemplate redis = require(redisTemplate.getIfAvailable(), "Redis 未启用或连不上");
        try {
            redis.opsForValue().set("demo:ping", "pong", Duration.ofMinutes(1));
            return ApiResponse.ok(Map.of("ping", redis.opsForValue().get("demo:ping")));
        } catch (RuntimeException ex) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Redis 不可用: " + ex.getMessage());
        }
    }

    /** 检查 demo_users 索引是否存在，用来确认 Elasticsearch 通了。 */
    @Operation(summary = "Elasticsearch Ping", description = "检查 demo_users 索引；无需登录")
    @SecurityRequirements
    @GetMapping("/es/ping")
    public ApiResponse<Map<String, Object>> esPing() {
        ElasticsearchOperations operations = require(elasticsearchOperations.getIfAvailable(), "Elasticsearch 未启用或连不上");
        try {
            boolean exists = operations.indexOps(IndexCoordinates.of("demo_users")).exists();
            return ApiResponse.ok(Map.of("index", "demo_users", "exists", exists));
        } catch (RuntimeException ex) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Elasticsearch 不可用: " + ex.getMessage());
        }
    }

    /** 按用户名模糊搜索，数据来自 Elasticsearch。 */
    @Operation(summary = "搜索用户", description = "ES 模糊搜用户名；需登录")
    @GetMapping("/es/users")
    public ApiResponse<List<UserDocument>> searchUsers(
            @Parameter(description = "关键词", required = true, example = "admin") @RequestParam String q) {
        UserSearchService search = require(userSearchService.getIfAvailable(), "Elasticsearch 未启用");
        return ApiResponse.ok(search.search(q));
    }

    /** 把 MySQL 里的用户重新写入 Elasticsearch。需要登录。 */
    @Operation(summary = "重建用户 ES 索引", description = "从 MySQL 全量写入 ES，并回填 Redis 用户缓存")
    @PostMapping("/es/users/reindex")
    public ApiResponse<Integer> reindexUsers() {
        UserSearchService search = require(userSearchService.getIfAvailable(), "Elasticsearch 未启用");
        // selectList(null) 是 MyBatis-Plus 查全表的写法。
        List<com.example.demo.user.User> users = userMapper.selectList(null);
        search.indexAll(users);
        users.forEach(user -> userCacheService.ifAvailable(cache -> cache.put(user)));
        return ApiResponse.ok(users.size());
    }

    /** Bean 不在时返回 503，避免 NPE 变成 500。 */
    private static <T> T require(T bean, String message) {
        if (bean == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, message);
        }
        return bean;
    }
}
