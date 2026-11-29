package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.SalaryFactorVO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 薪资影响因素。顺序按业务枚举固定，不按数值排序，否则用户看不出「经验越多薪资越高」的趋势。
 */
public class FactorQuery extends CachedStatQuery<SalaryFactorVO> {

    private static final List<String> EXPERIENCE_ORDER =
            List.of("应届及以下", "1-3年", "3-5年", "5-10年", "10年以上", "不限", "未知");
    private static final List<String> EDUCATION_ORDER =
            List.of("大专", "本科", "硕士", "博士", "不限", "未知");

    private final StatsMapper mapper;
    private final int ttl;
    private final String dimension;

    public FactorQuery(StatsCacheService cache, StatsMapper mapper, int ttl, String dimension) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
        this.dimension = dimension;
    }

    @Override
    protected String dimension() {
        return "salary-factor-" + dimension;
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<SalaryFactorVO> resultType() {
        return SalaryFactorVO.class;
    }

    @Override
    protected SalaryFactorVO queryFromDetail(JobFilter filter) {
        List<String> order = "education".equals(dimension) ? EDUCATION_ORDER : EXPERIENCE_ORDER;
        List<SalaryFactorVO.FactorPointVO> points = new ArrayList<>();
        for (Map<String, Object> row : mapper.factorStats(filter, dimension)) {
            points.add(new SalaryFactorVO.FactorPointVO(
                    RowValues.toStr(row.get("name")),
                    RowValues.toLong(row.get("cnt")),
                    RowValues.toInt(row.get("salaryMedian"))));
        }
        points.sort(Comparator.comparingInt(p -> {
            int index = order.indexOf(p.name());
            return index < 0 ? order.size() : index;
        }));
        return new SalaryFactorVO(dimension, points);
    }
}
