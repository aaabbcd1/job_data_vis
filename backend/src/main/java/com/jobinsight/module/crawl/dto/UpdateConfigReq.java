package com.jobinsight.module.crawl.dto;

public record UpdateConfigReq(
        String keyword,
        String cityCode,
        Integer maxPage,
        String cronExpr,
        Boolean enabled
) {
}
