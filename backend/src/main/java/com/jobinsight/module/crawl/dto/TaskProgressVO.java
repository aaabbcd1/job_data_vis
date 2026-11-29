package com.jobinsight.module.crawl.dto;

public record TaskProgressVO(
        Long taskId,
        String taskNo,
        String status,
        int pageDone,
        int pageTotal,
        int savedCount,
        int failCount,
        long elapsedMs,
        String heartbeat
) {
}
