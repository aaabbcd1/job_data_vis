package com.jobinsight.module.crawl.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CrawlTaskEntity {
    private Long id;
    private String taskNo;
    private Long configId;
    private String source;
    private String triggerType;
    private String triggerBy;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer pageTotal;
    private Integer pageDone;
    private Integer fetchedCount;
    private Integer savedCount;
    private Integer failCount;
    private String errorMsg;
    private LocalDateTime heartbeatTime;
    private LocalDateTime createdAt;
}
