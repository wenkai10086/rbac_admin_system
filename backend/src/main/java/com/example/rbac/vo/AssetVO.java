package com.example.rbac.vo;

import com.example.rbac.domain.Asset;

import java.time.LocalDateTime;

/**
 * 设备返回对象。
 */
public record AssetVO(
        Long id,
        String code,
        String name,
        String category,
        String status,
        String description,
        Long ownerId,
        String ownerName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static AssetVO from(Asset asset) {
        return new AssetVO(asset.getId(), asset.getCode(), asset.getName(), asset.getCategory(),
                asset.getStatus(), asset.getDescription(),
                asset.getOwner().getId(), asset.getOwner().getNickname() == null
                        ? asset.getOwner().getUsername() : asset.getOwner().getNickname(),
                asset.getCreatedAt(), asset.getUpdatedAt());
    }
}
