package com.jobinsight.module.crawl.dto;

import jakarta.validation.constraints.Size;

/**
 * 触发采集任务。指定 configId 时其余参数忽略；否则按 ad-hoc 参数创建临时配置。
 */
public record CreateTaskReq(
        Long configId,
        @Size(max = 32) String source,
        @Size(max = 64) String keyword,
        @Size(max = 12) String cityCode
) {
}
