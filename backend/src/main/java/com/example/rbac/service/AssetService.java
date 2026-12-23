package com.example.rbac.service;

import com.example.rbac.common.PageResult;
import com.example.rbac.dto.AssetRequest;
import com.example.rbac.vo.AssetVO;

import java.util.List;

/**
 * 设备（资产）服务。
 */
public interface AssetService {

    PageResult<AssetVO> page(String keyword, String status, String category, Long ownerId, int page, int size);

    AssetVO get(Long id);

    AssetVO create(AssetRequest request);

    AssetVO update(Long id, AssetRequest request);

    void delete(Long id);

    List<AssetVO> options();
}
