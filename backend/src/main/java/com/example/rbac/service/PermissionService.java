package com.example.rbac.service;

import com.example.rbac.vo.PermissionVO;

import java.util.List;

/**
 * 权限查询服务。
 */
public interface PermissionService {

    List<PermissionVO> listAll();
}
