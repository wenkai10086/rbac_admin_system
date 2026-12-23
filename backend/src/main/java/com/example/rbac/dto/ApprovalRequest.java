package com.example.rbac.dto;

import jakarta.validation.constraints.Size;

/**
 * 审批（通过 / 驳回）备注请求。
 */
public record ApprovalRequest(
        @Size(max = 300, message = "备注长度不能超过 300") String remark
) {
}
