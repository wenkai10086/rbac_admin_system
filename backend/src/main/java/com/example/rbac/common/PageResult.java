package com.example.rbac.common;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.function.Function;

/**
 * 分页返回结构。
 */
public record PageResult<T>(List<T> records, long total, int page, int size, long pages) {

    public static <E, V> PageResult<V> of(Page<E> page, Function<E, V> mapper) {
        List<V> records = page.getContent().stream().map(mapper).toList();
        return new PageResult<>(records, page.getTotalElements(), page.getNumber() + 1,
                page.getSize(), page.getTotalPages());
    }

    public static <T> PageResult<T> of(Page<T> page, Pageable pageable) {
        return new PageResult<>(page.getContent(), page.getTotalElements(), pageable.getPageNumber() + 1,
                pageable.getPageSize(), page.getTotalPages());
    }
}
