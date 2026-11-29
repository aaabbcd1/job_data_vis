package com.jobinsight.module.stats.vo;

import java.util.List;

public record CategoryVO(List<CategoryItemVO> categories) {

    public record CategoryItemVO(
            String category,
            long count,
            double ratio,
            Integer salaryMedian
    ) {
    }
}
