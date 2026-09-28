package com.example.demo.config;

import com.example.demo.security.RestAccessDeniedHandler;
import com.example.demo.security.RestAuthenticationEntryPoint;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Spring Security 总配置：哪些接口要登录、JWT 怎么验、跨域怎么放行。
 * <p>
 * 前后端分离时，浏览器不会带 Cookie 会话，而是自己在请求头里放 JWT：
 * {@code Authorization: Bearer xxxxx}。服务器每次只验这个字符串，不保存登录状态。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtProperties jwtProperties;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(JwtProperties jwtProperties,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtProperties = jwtProperties;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    /**
     * 过滤器链：每个 HTTP 请求都会先经过这里，再进入 Controller。
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // JWT 放在 Header 里，浏览器不会自动带上，不存在传统表单那种 CSRF 风险
                .csrf(AbstractHttpConfigurer::disable)
                // 允许前端页面（另一个端口）调用本 API
                .cors(Customizer.withDefaults())
                // 不创建 HttpSession，登录状态只靠 JWT
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 浏览器跨域预检请求
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 登录、注册必须匿名可访问，否则永远拿不到 token
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        // hello world 演示接口，无需登录
                        .requestMatchers("/api/hello-world").permitAll()
                        // Docker / 探活用；放行 health 与 info，其它 actuator 端点仍需登录
                        .requestMatchers("/actuator/health", "/actuator/health/**",
                                "/actuator/info").permitAll()
                        // Redis / ES 连通性检查，方便本地确认中间件
                        .requestMatchers("/api/redis/ping", "/api/es/ping").permitAll()
                        // springdoc Swagger UI 与 OpenAPI JSON（演示方便匿名可访问）
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**",
                                "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // hasRole("ADMIN") 实际检查的是权限名 ROLE_ADMIN
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // 其余接口都要带有效 JWT
                        .anyRequest().authenticated())
                // 让 Spring 自动从 Authorization 头取出 Bearer token 并校验
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                // 没登录返回 401 JSON，没权限返回 403 JSON（而不是跳转登录页）
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    /** 登录成功后用它签发 JWT。 */
    @Bean
    public JwtEncoder jwtEncoder() {
        return NimbusJwtEncoder.withSecretKey(secretKey())
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    /** 后续请求用同一个密钥验签。密钥不一样，token 就会被当成伪造。 */
    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    /**
     * 默认会去读 JWT 里的 scope 字段。我们签发时写的是 roles，所以这里改一下。
     * {@code setAuthorityPrefix("")} 是因为库里已经存了 ROLE_USER，不要再拼一层前缀。
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    /**
     * 密码必须加密后再入库。BCrypt 每次结果都不同，但校验时仍能对上原文。
     * 强度 12 表示计算更慢，暴力破解更难。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /** 登录时用：拿用户名密码去和数据库里的加密密码比对。 */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * 前后端分离时，前端页面的源（例如 http://localhost:5173）和后端 8080 不同，
     * 浏览器会拦截跨域请求，必须在这里放行。
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // 演示方便允许任意前端地址；上线应改成你的真实前端域名
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /** HS256 要求密钥至少 32 字节，见 application-dev/prod.yml 里的 app.jwt.secret。 */
    private SecretKey secretKey() {
        byte[] bytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
