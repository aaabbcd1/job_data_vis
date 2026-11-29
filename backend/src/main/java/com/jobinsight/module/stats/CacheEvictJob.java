package com.jobinsight.module.stats;

import com.jobinsight.module.stats.mapper.StatsMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 采集成功后由服务层负责失效统计缓存（采集层禁止写 stats:*）。
 * 通过 crawl_task 最近成功时间与 Redis 标记比对，跨进程感知采集完成。
 */
@Component
public class CacheEvictJob {

    private static final Logger log = LoggerFactory.getLogger(CacheEvictJob.class);
    private static final String MARKER_KEY = "cache:evict:marker";

    private final StatsMapper statsMapper;
    private final StatsCacheService cacheService;
    private final StringRedisTemplate redis;

    public CacheEvictJob(StatsMapper statsMapper, StatsCacheService cacheService,
                         StringRedisTemplate redis) {
        this.statsMapper = statsMapper;
        this.cacheService = cacheService;
        this.redis = redis;
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void evictAfterCrawl() {
        try {
            LocalDateTime last = statsMapper.lastSuccessEndTime();
            if (last == null) {
                return;
            }
            String marker = redis.opsForValue().get(MARKER_KEY);
            if (marker == null || last.isAfter(LocalDateTime.parse(marker))) {
                cacheService.evictAll();
                redis.opsForValue().set(MARKER_KEY, last.toString());
                log.info("检测到新的采集成功记录 {}，统计缓存已失效", last);
            }
        } catch (Exception ex) {
            log.warn("采集完成缓存失效检查失败: {}", ex.getMessage());
        }
    }
}
