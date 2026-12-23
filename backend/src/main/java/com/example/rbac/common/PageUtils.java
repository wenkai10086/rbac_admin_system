package com.example.rbac.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * 分页参数归一化，避免非法页码 / 每页数量。
 */
public final class PageUtils {

    private static final int MAX_SIZE = 100;

    private PageUtils() {
    }

    public static Pageable of(int page, int size, Sort sort) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return PageRequest.of(safePage, safeSize, sort);
    }
}
