package com.example.rbac.service.impl;

import com.example.rbac.common.BusinessException;
import com.example.rbac.common.ErrorCode;
import com.example.rbac.domain.Role;
import com.example.rbac.domain.TokenBlacklist;
import com.example.rbac.domain.User;
import com.example.rbac.dto.LoginRequest;
import com.example.rbac.dto.RegisterRequest;
import com.example.rbac.repository.RoleRepository;
import com.example.rbac.repository.TokenBlacklistRepository;
import com.example.rbac.repository.UserRepository;
import com.example.rbac.security.JwtService;
import com.example.rbac.security.SecurityUtils;
import com.example.rbac.security.UserPrincipal;
import com.example.rbac.security.UserPrincipalLoader;
import com.example.rbac.service.AuthService;
import com.example.rbac.vo.CurrentUserVO;
import com.example.rbac.vo.LoginVO;
import com.example.rbac.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    /** 新注册用户默认分配的最低权限角色 */
    private static final String DEFAULT_ROLE_CODE = "EMPLOYEE";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserPrincipalLoader userPrincipalLoader;

    public AuthServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           TokenBlacklistRepository tokenBlacklistRepository,
                           PasswordEncoder passwordEncoder,
                           JwtService jwtService,
                           UserPrincipalLoader userPrincipalLoader) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.tokenBlacklistRepository = tokenBlacklistRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userPrincipalLoader = userPrincipalLoader;
    }

    @Override
    @Transactional
    public LoginVO login(LoginRequest request) {
        String account = request.account().trim();
        User user = userRepository.findByUsername(account)
                .or(() -> userRepository.findByEmail(account))
                .orElse(null);
        // 统一提示，不泄露「用户不存在」还是「密码错误」
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        UserPrincipal principal = userPrincipalLoader.load(user.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.FORBIDDEN, "账号状态异常，无法登录"));
        String token = jwtService.generateToken(principal);
        return new LoginVO(token, "Bearer", jwtService.expirationSeconds(),
                buildCurrentUser(user, principal));
    }

    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.CONFLICT, "邮箱已被注册");
        }
        Role defaultRole = roleRepository.findByCode(DEFAULT_ROLE_CODE)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "默认角色未初始化"));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        // BCrypt 加盐哈希，数据库中不保存明文
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname() == null || request.nickname().isBlank() ? username : request.nickname().trim());
        user.setStatus("ENABLED");
        Set<Role> roles = new LinkedHashSet<>();
        roles.add(defaultRole);
        user.setRoles(roles);
        return UserVO.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public void logout(String jti, LocalDateTime expiresAt, Long userId) {
        if (jti == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!tokenBlacklistRepository.existsByJti(jti)) {
            TokenBlacklist blacklist = new TokenBlacklist();
            blacklist.setJti(jti);
            blacklist.setUserId(userId);
            blacklist.setExpiresAt(expiresAt);
            tokenBlacklistRepository.save(blacklist);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserVO currentUser() {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return buildCurrentUser(user, principal);
    }

    private CurrentUserVO buildCurrentUser(User user, UserPrincipal principal) {
        List<String> roles = principal.roles().stream().sorted().toList();
        List<String> permissions = principal.permissions().stream().sorted().toList();
        return new CurrentUserVO(user.getId(), user.getUsername(), user.getEmail(), user.getNickname(),
                roles, permissions);
    }
}
