package com.jobinsight.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 缓存 TTL 集中配置，禁止在查询类中硬编码。
 */
@Data
@Component
@ConfigurationProperties(prefix = "jobinsight.cache")
public class CacheProperties {
    private boolean enabled = true;
    private int overviewTtl = 600;
    private int salaryTtl = 1800;
    private int cityTtl = 1800;
    private int skillTtl = 1800;
    private int eduTtl = 3600;
    private int categoryTtl = 1800;
    private int trendTtl = 1800;
    private int factorTtl = 3600;
}
