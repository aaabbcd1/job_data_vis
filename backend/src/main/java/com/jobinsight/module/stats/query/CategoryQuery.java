package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.CategoryVO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 岗位类别结构。日期区间不含今日时优先读 daily_stat。
 */
public class CategoryQuery extends CachedStatQuery<CategoryVO> {

    private final StatsMapper mapper;
    private final int ttl;

    public CategoryQuery(StatsCacheService cache, StatsMapper mapper, int ttl) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    protected String dimension() {
        return "category";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<CategoryVO> resultType() {
        return CategoryVO.class;
    }

    @Override
    protected CategoryVO queryFromAggregate(JobFilter filter) {
        if (!aggregateAvailable(filter)) {
            return null;
        }
        List<Map<String, Object>> rows = mapper.aggregateCategoryStats(filter);
        if (rows.isEmpty()) {
            return null;
        }
        long total = rows.stream().mapToLong(r -> RowValues.toLong(r.get("cnt"))).sum();
        return assemble(rows, total);
    }

    @Override
    protected CategoryVO queryFromDetail(JobFilter filter) {
        long total = mapper.countJobs(filter);
        List<Map<String, Object>> rows = mapper.categoryStats(filter);
        Map<String, Integer> medians = new HashMap<>();
        for (Map<String, Object> row : mapper.categoryMedians(filter)) {
            medians.put(RowValues.toStr(row.get("category")),
                    RowValues.toInt(row.get("salaryMedian")));
        }
        for (Map<String, Object> row : rows) {
            row.put("salaryMedian", medians.get(RowValues.toStr(row.get("category"))));
        }
        return assemble(rows, total);
    }

    private CategoryVO assemble(List<Map<String, Object>> rows, long total) {
        List<CategoryVO.CategoryItemVO> categories = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            long count = RowValues.toLong(row.get("cnt"));
            categories.add(new CategoryVO.CategoryItemVO(
                    RowValues.toStr(row.get("category")), count,
                    RowValues.ratio(count, total),
                    RowValues.toInt(row.get("salaryMedian"))));
        }
        return new CategoryVO(categories);
    }

    private boolean aggregateAvailable(JobFilter filter) {
        LocalDate minDate = mapper.minAggregateDate();
        LocalDate maxDate = mapper.maxAggregateDate();
        return !filter.detailOnly()
                && filter.getEndDate() != null
                && filter.getEndDate().isBefore(LocalDate.now())
                && minDate != null && maxDate != null
                && !minDate.isAfter(filter.getStartDate())
                && !maxDate.isBefore(filter.getEndDate());
    }
}
