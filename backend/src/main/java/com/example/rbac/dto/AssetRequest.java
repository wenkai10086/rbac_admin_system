package com.example.rbac.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 设备新增 / 修改请求。
 */
public record AssetRequest(
        @NotBlank(message = "设备编号不能为空")
        @Pattern(regexp = "^[A-Za-z0-9_-]{2,50}$", message = "设备编号为 2-50 位字母、数字、下划线或中划线")
        String code,

        @NotBlank(message = "设备名称不能为空")
        @Size(max = 100, message = "设备名称长度不能超过 100")
        String name,

        @NotBlank(message = "设备分类不能为空")
        @Size(max = 50, message = "设备分类长度不能超过 50")
        String category,

        @NotBlank(message = "设备状态不能为空")
        @Pattern(regexp = "AVAILABLE|IN_USE|MAINTENANCE", message = "设备状态只能是 AVAILABLE / IN_USE / MAINTENANCE")
        String status,

        @Size(max = 300, message = "描述长度不能超过 300")
        String description
) {
}
