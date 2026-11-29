package com.jobinsight.module.stats.query;

import com.jobinsight.common.util.FilterHashUtil;
import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;

import java.util.Optional;

/**
 * 缓存三态模板：缓存 -> 预聚合 -> 明细兜底。
 * 用模板方法而非注解缓存，因为注解无法表达「汇总为空时回退明细」这一分支。
 */
public abstract class CachedStatQuery<T> {

    protected final StatsCacheService cache;

    protected CachedStatQuery(StatsCacheService cache) {
        this.cache = cache;
    }

    protected abstract String dimension();

    protected abstract int ttlSeconds();

    protected abstract Class<T> resultType();

    /** 无预聚合可用的查询返回 null，由明细兜底。 */
    protected T queryFromAggregate(JobFilter filter) {
        return null;
    }

    protected abstract T queryFromDetail(JobFilter filter);

    protected boolean isEmpty(T result) {
        return result == null;
    }

    protected String cacheKey(JobFilter filter) {
        return "stats:" + dimension() + ":" + FilterHashUtil.hash(filter);
    }

    public T execute(JobFilter filter) {
        String key = cacheKey(filter);
        Optional<T> cached = cache.get(key, resultType());
        if (cached.isPresent()) {
            return cached.get();
        }
        T result = queryFromAggregate(filter);
        if (isEmpty(result)) {
            result = queryFromDetail(filter);
        }
        cache.put(key, result, ttlSeconds());
        return result;
    }
}
