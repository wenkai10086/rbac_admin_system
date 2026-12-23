package com.example.rbac.service;

import com.example.rbac.common.PageResult;
import com.example.rbac.dto.ReservationCreateRequest;
import com.example.rbac.dto.ReservationUpdateRequest;
import com.example.rbac.vo.ReservationVO;

/**
 * 设备预约服务（含状态流转）。
 */
public interface ReservationService {

    PageResult<ReservationVO> page(String keyword, String status, Long assetId, boolean mineOnly,
                                   int page, int size);

    ReservationVO get(Long id);

    ReservationVO create(ReservationCreateRequest request);

    ReservationVO update(Long id, ReservationUpdateRequest request);

    void delete(Long id);

    ReservationVO approve(Long id, String remark);

    ReservationVO reject(Long id, String remark);

    ReservationVO complete(Long id);

    ReservationVO cancel(Long id);
}
