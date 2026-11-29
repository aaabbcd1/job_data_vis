package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.SalaryDistributionVO;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 薪资分布：7 个固定桶，左闭右开，最后一桶 >50000；面议单独返回，不并入任何桶。
 */
public class SalaryQuery extends CachedStatQuery<SalaryDistributionVO> {

    private static final List<Bucket> BUCKETS = List.of(
            new Bucket("B1", "<5K", 0, 5000),
            new Bucket("B2", "5-8K", 5000, 8000),
            new Bucket("B3", "8-12K", 8000, 12000),
            new Bucket("B4", "12-20K", 12000, 20000),
            new Bucket("B5", "20-30K", 20000, 30000),
            new Bucket("B6", "30-50K", 30000, 50000),
            new Bucket("B7", ">50K", 50000, Integer.MAX_VALUE)
    );

    private final StatsMapper mapper;
    private final int ttl;

    public SalaryQuery(StatsCacheService cache, StatsMapper mapper, int ttl) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    protected String dimension() {
        return "salary";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<SalaryDistributionVO> resultType() {
        return SalaryDistributionVO.class;
    }

    @Override
    protected SalaryDistributionVO queryFromDetail(JobFilter filter) {
        Map<String, Map<String, Object>> rows = new HashMap<>();
        for (Map<String, Object> row : mapper.salaryBuckets(filter)) {
            rows.put(RowValues.toStr(row.get("bucket")), row);
        }
        long validTotal = rows.values().stream().mapToLong(r -> RowValues.toLong(r.get("cnt"))).sum();
        long unknown = mapper.countSalaryUnknown(filter);
        long denominator = validTotal + unknown;

        List<SalaryDistributionVO.SalaryBucketVO> buckets = new ArrayList<>(BUCKETS.size());
        for (Bucket bucket : BUCKETS) {
            Map<String, Object> row = rows.getOrDefault(bucket.key, Map.of());
            long count = RowValues.toLong(row.get("cnt"));
            buckets.add(new SalaryDistributionVO.SalaryBucketVO(
                    bucket.label, bucket.min, bucket.max, count,
                    RowValues.ratio(count, validTotal),
                    RowValues.toInt(row.get("median"))));
        }
        return new SalaryDistributionVO(buckets, unknown,
                RowValues.ratio(unknown, denominator), validTotal);
    }

    private record Bucket(String key, String label, int min, int max) {
    }
}
