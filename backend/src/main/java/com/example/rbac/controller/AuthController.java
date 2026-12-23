package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.dto.LoginRequest;
import com.example.rbac.dto.RegisterRequest;
import com.example.rbac.security.JwtAuthenticationFilter;
import com.example.rbac.service.AuthService;
import com.example.rbac.vo.CurrentUserVO;
import com.example.rbac.vo.LoginVO;
import com.example.rbac.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * 认证接口：注册 / 登录 / 退出登录 / 当前用户信息。
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证", description = "注册、登录、退出登录、当前用户权限")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "注册", description = "用户名与邮箱唯一校验，密码由后端校验强度并以 BCrypt 存储，默认分配最低权限角色")
    public ApiResponse<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success("注册成功", authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "登录", description = "支持用户名或邮箱登录，返回 JWT（含过期时间）；失败提示统一为「用户名或密码错误」")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success("登录成功", authService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "服务端将当前 Token 的 jti 写入黑名单，旧 Token 立即失效（再调用接口返回 401）")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String jti = (String) request.getAttribute(JwtAuthenticationFilter.ATTR_JTI);
        Date expiresAt = (Date) request.getAttribute(JwtAuthenticationFilter.ATTR_EXPIRES_AT);
        Long userId = (Long) request.getAttribute("jwt.userId");
        LocalDateTime expireTime = expiresAt == null ? LocalDateTime.now()
                : LocalDateTime.ofInstant(expiresAt.toInstant(), ZoneId.systemDefault());
        authService.logout(jti, expireTime, userId);
        return ApiResponse.success("退出成功", null);
    }

    @GetMapping("/me")
    @Operation(summary = "当前用户信息", description = "返回当前登录用户的角色与权限列表，供前端渲染菜单 / 按钮")
    public ApiResponse<CurrentUserVO> me() {
        return ApiResponse.success(authService.currentUser());
    }
}
