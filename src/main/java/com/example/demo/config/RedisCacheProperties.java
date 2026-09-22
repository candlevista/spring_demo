package com.example.demo.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 对应 application.yml 里的 app.redis.* 配置。 */
@ConfigurationProperties(prefix = "app.redis")
public class RedisCacheProperties {

    /** 对应 yaml 里的 app.redis.user-cache-ttl，例如 10m。 */
    private Duration userCacheTtl = Duration.ofMinutes(10);

    /** 商品详情 Spring Cache（products）TTL。 */
    private Duration productCacheTtl = Duration.ofMinutes(10);

    /** 订单详情编程式缓存 TTL。 */
    private Duration orderCacheTtl = Duration.ofMinutes(10);

    public Duration getUserCacheTtl() {
        return userCacheTtl;
    }

    public void setUserCacheTtl(Duration userCacheTtl) {
        this.userCacheTtl = userCacheTtl;
    }

    public Duration getProductCacheTtl() {
        return productCacheTtl;
    }

    public void setProductCacheTtl(Duration productCacheTtl) {
        this.productCacheTtl = productCacheTtl;
    }

    public Duration getOrderCacheTtl() {
        return orderCacheTtl;
    }

    public void setOrderCacheTtl(Duration orderCacheTtl) {
        this.orderCacheTtl = orderCacheTtl;
    }
}
