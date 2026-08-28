package com.example.demo.auth;

import com.example.demo.auth.dto.LoginRequest;
import com.example.demo.auth.dto.RegisterRequest;
import com.example.demo.auth.dto.TokenResponse;
import com.example.demo.auth.dto.UserInfoResponse;
import com.example.demo.common.BusinessException;
import com.example.demo.security.JwtService;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import java.util.List;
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
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
            UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        // 必须存加密后的密码，绝不能把明文写进数据库
        User user = userRepository.save(new User(
                request.username(),
                passwordEncoder.encode(request.password()),
                "ROLE_USER"));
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
        return toTokenResponse(authentication);
    }

    public UserInfoResponse currentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"));
        return new UserInfoResponse(user.getId(), user.getUsername(), List.of(user.getRole()));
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
