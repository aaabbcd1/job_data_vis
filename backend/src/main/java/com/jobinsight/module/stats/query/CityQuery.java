package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.CityCompareVO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 城市对比。日期区间不含今日且无明细专属筛选时，优先读 daily_stat。
 */
public class CityQuery extends CachedStatQuery<CityCompareVO> {

    private final StatsMapper mapper;
    private final int ttl;
    private final int topN;

    public CityQuery(StatsCacheService cache, StatsMapper mapper, int ttl, int topN) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
        this.topN = topN;
    }

    @Override
    protected String dimension() {
        return "city";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<CityCompareVO> resultType() {
        return CityCompareVO.class;
    }

    @Override
    protected String cacheKey(JobFilter filter) {
        // topN 影响结果，必须进入缓存键，否则不同 top 会串数据
        return super.cacheKey(filter) + ":t" + topN;
    }

    @Override
    protected CityCompareVO queryFromAggregate(JobFilter filter) {
        if (!aggregateAvailable(filter)) {
            return null;
        }
        Long total = mapper.aggregateTotal(filter);
        if (total == null || total == 0) {
            return null;
        }
        List<Map<String, Object>> rows = mapper.aggregateCityStats(filter, topN);
        return assemble(rows, total);
    }

    @Override
    protected CityCompareVO queryFromDetail(JobFilter filter) {
        long total = mapper.countJobs(filter);
        List<Map<String, Object>> rows = mapper.cityStats(filter, topN);
        Map<String, Integer> medians = new HashMap<>();
        for (Map<String, Object> row : mapper.cityMedians(filter)) {
            medians.put(RowValues.toStr(row.get("cityCode")), RowValues.toInt(row.get("salaryMedian")));
        }
        for (Map<String, Object> row : rows) {
            row.put("salaryMedian", medians.get(RowValues.toStr(row.get("cityCode"))));
        }
        return assemble(rows, total);
    }

    private CityCompareVO assemble(List<Map<String, Object>> rows, long total) {
        List<CityCompareVO.CityItemVO> cities = new ArrayList<>(rows.size());
        long topSum = 0;
        long maxCount = 0;
        for (Map<String, Object> row : rows) {
            long count = RowValues.toLong(row.get("cnt"));
            topSum += count;
            maxCount = Math.max(maxCount, count);
            cities.add(new CityCompareVO.CityItemVO(
                    RowValues.toStr(row.get("cityCode")),
                    RowValues.toStr(row.get("cityName")),
                    count,
                    RowValues.toInt(row.get("salaryMedian")),
                    RowValues.ratio(count, total)));
        }
        return new CityCompareVO(cities, Math.max(total - topSum, 0), maxCount);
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
