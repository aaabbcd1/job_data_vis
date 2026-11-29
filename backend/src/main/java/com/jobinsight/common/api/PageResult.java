package com.jobinsight.common.api;

import java.util.List;

/**
 * 分页响应。page 从 1 开始，size 上限 100。
 */
public record PageResult<T>(long total, int pages, int page, int size, List<T> list) {

    public static <T> PageResult<T> of(long total, int page, int size, List<T> list) {
        int pages = size <= 0 ? 0 : (int) ((total + size - 1) / size);
        return new PageResult<>(total, pages, page, size, list);
    }
}
