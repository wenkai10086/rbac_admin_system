package com.example.rbac.service;

import com.example.rbac.dto.LoginRequest;
import com.example.rbac.dto.RegisterRequest;
import com.example.rbac.vo.CurrentUserVO;
import com.example.rbac.vo.LoginVO;
import com.example.rbac.vo.UserVO;

import java.time.LocalDateTime;

/**
 * 认证服务：注册 / 登录 / 退出 / 当前用户信息。
 */
public interface AuthService {

    LoginVO login(LoginRequest request);

    UserVO register(RegisterRequest request);

    void logout(String jti, LocalDateTime expiresAt, Long userId);

    CurrentUserVO currentUser();
}
