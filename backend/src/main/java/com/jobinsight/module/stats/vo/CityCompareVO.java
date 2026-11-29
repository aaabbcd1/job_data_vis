package com.jobinsight.module.stats.vo;

import java.util.List;

public record CityCompareVO(
        List<CityItemVO> cities,
        long otherCount,
        long maxCount
) {
    public record CityItemVO(
            String cityCode,
            String cityName,
            long count,
            Integer salaryMedian,
            double ratio
    ) {
    }
}
