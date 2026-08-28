package com.example.demo.security;

import com.example.demo.config.JwtProperties;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * 负责「造」JWT。验 token 由 SecurityConfig 里的 JwtDecoder 自动完成，这里不用再写。
 * <p>
 * JWT 长这样：{@code 头部.载荷.签名}。载荷里有用户名、角色、过期时间，任何人都能解码看到，
 * 所以不要往里面放密码。签名用来证明内容没被篡改。
 */
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public JwtService(JwtEncoder jwtEncoder, JwtProperties jwtProperties) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
    }

    /** 根据当前登录用户生成 access token 字符串，前端之后每次请求都要带上它。 */
    public String createAccessToken(Authentication authentication) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(jwtProperties.getExpiration());
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // claims = JWT 载荷里的字段
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.getIssuer())   // iss：谁签发的
                .subject(authentication.getName())   // sub：用户名，之后 authentication.getName() 就是它
                .id(UUID.randomUUID().toString())    // jti：这张 token 的唯一编号
                .issuedAt(now)                       // iat：签发时间
                .expiresAt(expiresAt)                // exp：过期时间，过了验签会失败
                .claim("roles", roles)               // 自定义字段，给权限判断用
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getExpiresInSeconds() {
        return jwtProperties.getExpiration().toSeconds();
    }

    public static List<String> roleNames(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream().map(GrantedAuthority::getAuthority).toList();
    }
}
