package com.jobinsight.module.crawl.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CrawlConfigEntity {
    private Long id;
    private String source;
    private String keyword;
    private String cityCode;
    private Integer salaryMin;
    private Integer salaryMax;
    private Integer maxPage;
    private String cronExpr;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
