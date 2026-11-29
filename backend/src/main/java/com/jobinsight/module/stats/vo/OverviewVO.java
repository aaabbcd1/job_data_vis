package com.jobinsight.module.stats.vo;

import java.time.LocalDateTime;

public record OverviewVO(
        long total,
        long newToday,
        Integer salaryMedian,
        long cityCount,
        long companyCount,
        TopSkillVO topSkill,
        LocalDateTime updatedAt
) {
    public record TopSkillVO(Integer skillId, String name, double ratio) {
    }
}
