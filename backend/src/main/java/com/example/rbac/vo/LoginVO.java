package com.example.rbac.vo;

/**
 * 登录成功返回对象（Token 类型与过期秒数）。
 */
public record LoginVO(String token, String tokenType, long expiresIn, CurrentUserVO user) {
}
