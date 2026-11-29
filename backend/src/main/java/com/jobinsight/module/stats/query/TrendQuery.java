package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.TrendVO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 日新增趋势：缺口日期补 0（FR-22）；无有效薪资的日期 median 为 null，前端保持断点。
 */
public class TrendQuery extends CachedStatQuery<TrendVO> {

    private final StatsMapper mapper;
    private final int ttl;

    public TrendQuery(StatsCacheService cache, StatsMapper mapper, int ttl) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    protected String dimension() {
        return "trend";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<TrendVO> resultType() {
        return TrendVO.class;
    }

    @Override
    protected TrendVO queryFromAggregate(JobFilter filter) {
        LocalDate minDate = mapper.minAggregateDate();
        LocalDate maxDate = mapper.maxAggregateDate();
        Long total = mapper.aggregateTotal(filter);
        if (minDate == null || maxDate == null || total == null || total == 0
                || minDate.isAfter(filter.getStartDate())
                || maxDate.isBefore(filter.getEndDate())
                || !filter.getEndDate().isBefore(LocalDate.now())) {
            return null;
        }
        return assemble(filter,
                mapper.aggregateTrendCounts(filter),
                mapper.aggregateTrendMedians(filter));
    }

    @Override
    protected TrendVO queryFromDetail(JobFilter filter) {
        return assemble(filter, mapper.trendCounts(filter), mapper.trendMedians(filter));
    }

    private TrendVO assemble(JobFilter filter, List<Map<String, Object>> countRows,
                             List<Map<String, Object>> medianRows) {
        Map<LocalDate, Long> counts = new HashMap<>();
        for (Map<String, Object> row : countRows) {
            counts.put(RowValues.toDate(row.get("statDate")), RowValues.toLong(row.get("cnt")));
        }
        Map<LocalDate, Integer> medians = new HashMap<>();
        for (Map<String, Object> row : medianRows) {
            medians.put(RowValues.toDate(row.get("statDate")), RowValues.toInt(row.get("salaryMedian")));
        }
        List<LocalDate> dates = new ArrayList<>();
        List<Long> jobCount = new ArrayList<>();
        List<Integer> salaryMedian = new ArrayList<>();
        List<TrendVO.AnomalyVO> anomalies = new ArrayList<>();
        LocalDate cursor = filter.getStartDate();
        while (!cursor.isAfter(filter.getEndDate())) {
            long count = counts.getOrDefault(cursor, 0L);
            dates.add(cursor);
            jobCount.add(count);
            salaryMedian.add(medians.get(cursor));
            if (count == 0) {
                anomalies.add(new TrendVO.AnomalyVO(cursor, "ZERO"));
            }
            cursor = cursor.plusDays(1);
        }
        return new TrendVO(dates, jobCount, salaryMedian, anomalies);
    }
}
