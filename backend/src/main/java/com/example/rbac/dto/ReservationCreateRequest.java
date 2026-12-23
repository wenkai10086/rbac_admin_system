package com.example.rbac.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 创建预约单请求。
 */
public record ReservationCreateRequest(
        @NotNull(message = "请选择设备") Long assetId,

        @NotBlank(message = "预约用途不能为空")
        @Size(max = 300, message = "预约用途长度不能超过 300")
        String purpose,

        @NotNull(message = "开始时间不能为空")
        @Future(message = "开始时间必须晚于当前时间")
        LocalDateTime startTime,

        @NotNull(message = "结束时间不能为空")
        @Future(message = "结束时间必须晚于当前时间")
        LocalDateTime endTime
) {
}
