package com.jobinsight.module.stats.vo;

import java.time.LocalDate;
import java.util.List;

public record TrendVO(
        List<LocalDate> dates,
        List<Long> jobCount,
        List<Integer> salaryMedian,
        List<AnomalyVO> anomalies
) {
    public record AnomalyVO(LocalDate date, String type) {
    }
}
