package com.jobinsight.module.stats;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 统计缓存。Redis 不可用时降级为直查数据库（fail-open），不阻塞首屏。
 * 缓存键固定 stats:{维度}:{filterHash}，值统一 JSON，禁止 Java 原生序列化。
 */
@Service
public class StatsCacheService {

    private static final Logger log = LoggerFactory.getLogger(StatsCacheService.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public StatsCacheService(StringRedisTemplate redis,
                             ObjectMapper objectMapper,
                             @Value("${jobinsight.cache.enabled:true}") boolean enabled) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            String json = redis.opsForValue().get(key);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, type));
        } catch (Exception ex) {
            // 脏值必须删除并回源，否则会持续返回错误数据
            log.warn("缓存读取失败 key={} error={}", key, ex.getMessage());
            safeDelete(key);
            return Optional.empty();
        }
    }

    public void put(String key, Object value, int ttlSeconds) {
        if (!enabled || value == null) {
            return;
        }
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value),
                    java.time.Duration.ofSeconds(ttlSeconds));
        } catch (Exception ex) {
            log.warn("缓存写入失败 key={} error={}", key, ex.getMessage());
        }
    }

    /** 采集成功或预聚合完成后清理 stats:*，用 SCAN + UNLINK 分批，禁止 KEYS *。 */
    public void evictAll() {
        if (!enabled) {
            return;
        }
        try {
            ScanOptions options = ScanOptions.scanOptions().match("stats:*").count(500).build();
            List<String> batch = new ArrayList<>(500);
            try (Cursor<String> cursor = redis.scan(options)) {
                while (cursor.hasNext()) {
                    batch.add(cursor.next());
                    if (batch.size() >= 500) {
                        redis.unlink(batch);
                        batch.clear();
                    }
                }
            }
            if (!batch.isEmpty()) {
                redis.unlink(batch);
            }
            log.info("统计缓存已清理");
        } catch (Exception ex) {
            log.warn("统计缓存清理失败: {}", ex.getMessage());
        }
    }

    private void safeDelete(String key) {
        try {
            redis.delete(key);
        } catch (Exception ignored) {
            // 删除失败不改变主流程
        }
    }
}
