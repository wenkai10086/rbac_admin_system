package com.example.rbac.security;

import com.example.rbac.repository.TokenBlacklistRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * JWT 认证过滤器：
 * 1. 解析 Bearer Token；
 * 2. 校验 jti 是否在黑名单中（退出登录后旧 Token 立即返回 401）；
 * 3. 从数据库加载最新的角色与权限（权限实时生效）。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ATTR_JTI = "jwt.jti";
    public static final String ATTR_EXPIRES_AT = "jwt.expiresAt";

    private final JwtService jwtService;
    private final UserPrincipalLoader userPrincipalLoader;
    private final TokenBlacklistRepository tokenBlacklistRepository;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   UserPrincipalLoader userPrincipalLoader,
                                   TokenBlacklistRepository tokenBlacklistRepository) {
        this.jwtService = jwtService;
        this.userPrincipalLoader = userPrincipalLoader;
        this.tokenBlacklistRepository = tokenBlacklistRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtService.parse(token);
                String jti = claims.getId();
                Long userId = Long.valueOf(claims.getSubject());
                if (jti != null && !tokenBlacklistRepository.existsByJti(jti)) {
                    Optional<UserPrincipal> principal = userPrincipalLoader.load(userId);
                    principal.ifPresent(p -> {
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(p, null, p.authorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
                    request.setAttribute(ATTR_JTI, jti);
                    request.setAttribute(ATTR_EXPIRES_AT, claims.getExpiration());
                    request.setAttribute("jwt.userId", userId);
                }
            } catch (Exception ex) {
                // Token 无效：不设置认证信息，后续由 EntryPoint 返回 401
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
