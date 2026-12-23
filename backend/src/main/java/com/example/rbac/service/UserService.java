package com.example.rbac.service;

import com.example.rbac.common.PageResult;
import com.example.rbac.dto.UserCreateRequest;
import com.example.rbac.dto.UserUpdateRequest;
import com.example.rbac.vo.UserVO;

import java.util.List;

/**
 * 用户管理服务（管理员使用）。
 */
public interface UserService {

    PageResult<UserVO> page(String keyword, String status, Long roleId, int page, int size);

    UserVO get(Long id);

    UserVO create(UserCreateRequest request);

    UserVO update(Long id, UserUpdateRequest request);

    void delete(Long id);

    void updateStatus(Long id, String status);

    void assignRoles(Long id, List<Long> roleIds);
}
