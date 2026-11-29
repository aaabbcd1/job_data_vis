package com.jobinsight.module.stats.vo;

import java.util.List;

public record SalaryDistributionVO(
        List<SalaryBucketVO> buckets,
        long unknownCount,
        double unknownRatio,
        long validTotal
) {
    public record SalaryBucketVO(
            String label,
            int min,
            int max,
            long count,
            double ratio,
            Integer median
    ) {
    }
}
