package com.jobinsight.module.stats.vo;

import java.util.List;

public record SkillsVO(
        List<SkillItemVO> skills,
        long totalJobs
) {
    public record SkillItemVO(
            Integer skillId,
            String name,
            String category,
            long count,
            double ratio,
            Integer salaryMedian
    ) {
    }
}
