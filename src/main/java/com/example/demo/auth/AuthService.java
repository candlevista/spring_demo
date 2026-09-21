package com.example.demo.auth;

import com.example.demo.auth.dto.LoginRequest;
import com.example.demo.auth.dto.RegisterRequest;
import com.example.demo.auth.dto.TokenResponse;
import com.example.demo.auth.dto.UserInfoResponse;
import com.example.demo.common.BusinessException;
import com.example.demo.security.JwtService;
import com.example.demo.user.User;
import com.example.demo.user.UserCacheService;
import com.example.demo.user.UserMapper;
import com.example.demo.user.search.UserSearchService;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 注册、登录、查询当前用户。密码比对和发 JWT 都在这里完成。 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<UserCacheService> userCacheService;
    private final ObjectProvider<UserSearchService> userSearchService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
            UserMapper userMapper, PasswordEncoder passwordEncoder,
            ObjectProvider<UserCacheService> userCacheService,
            ObjectProvider<UserSearchService> userSearchService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.userCacheService = userCacheService;
        this.userSearchService = userSearchService;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userMapper.existsByUsername(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        // 必须存加密后的密码，绝不能把明文写进数据库
        User user = new User(
                request.username(),
                passwordEncoder.encode(request.password()),
                "ROLE_USER");
        userMapper.insert(user);
        // Redis / ES 没开时 ObjectProvider 拿不到 Bean，这里会自动跳过。
        syncCacheAndSearch(user);
        // 注册成功后直接当成已登录，省得再调一次 login
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                user.getUsername(),
                null,
                List.of(() -> user.getRole()));
        return toTokenResponse(authentication);
    }

    public TokenResponse login(LoginRequest request) {
        // 内部会调用 AppUserDetailsService 查用户，再用 BCrypt 比对密码
        // 失败会抛 BadCredentialsException，由 GlobalExceptionHandler 转成 401
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        userMapper.findByUsername(request.username()).ifPresent(this::syncCacheAndSearch);
        return toTokenResponse(authentication);
    }

    public UserInfoResponse currentUser(String username) {
        UserCacheService cache = userCacheService.getIfAvailable();
        if (cache != null) {
            var cached = cache.get(username);
            if (cached.isPresent()) {
                return cached.get();
            }
        }
        User user = userMapper.findByUsername(username)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"));
        // 缓存未命中时回源 MySQL，再回填 Redis，下次就能打中。
        if (cache != null) {
            cache.put(user);
        }
        return new UserInfoResponse(user.getId(), user.getUsername(), List.of(user.getRole()));
    }

    /** 登录/注册成功后同步 Redis 缓存和 ES 索引，失败只打日志，不回滚登录。 */
    private void syncCacheAndSearch(User user) {
        userCacheService.ifAvailable(cache -> cache.put(user));
        userSearchService.ifAvailable(search -> search.index(user));
    }

    private TokenResponse toTokenResponse(Authentication authentication) {
        return new TokenResponse(
                jwtService.createAccessToken(authentication),
                "Bearer",
                jwtService.getExpiresInSeconds(),
                authentication.getName(),
                JwtService.roleNames(authentication.getAuthorities()));
    }
}
