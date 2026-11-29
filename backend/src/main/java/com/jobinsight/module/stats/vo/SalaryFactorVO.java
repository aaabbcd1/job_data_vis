package com.jobinsight.module.stats.vo;

import java.util.List;

public record SalaryFactorVO(String dimension, List<FactorPointVO> points) {

    public record FactorPointVO(String name, long count, Integer salaryMedian) {
    }
}
