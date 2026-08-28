package com.example.demo.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 对应 application.properties 里的 app.jwt.* 配置。
 * 改配置文件即可调整密钥、签发者和过期时间，不用改 Java 代码。
 */
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** 签名密钥，至少 32 字节。泄露后别人就能伪造 token，生产环境务必换掉。 */
    private String secret;

    /** 签发者，写进 JWT 的 iss 字段，方便以后区分是哪个服务发的。 */
    private String issuer = "demo-api";

    /** token 有效期，例如 2h。过期后前端需要重新登录。 */
    private Duration expiration = Duration.ofHours(2);

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public Duration getExpiration() {
        return expiration;
    }

    public void setExpiration(Duration expiration) {
        this.expiration = expiration;
    }
}
