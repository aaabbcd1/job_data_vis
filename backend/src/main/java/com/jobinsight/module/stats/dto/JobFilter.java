package com.jobinsight.module.stats.dto;

import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

/**
 * 全局筛选条件。所有统计接口共用，保证同一筛选在全站得到同一批数据。
 * 使用普通类而非 record：MyBatis 动态 SQL 依赖 getter 访问属性。
 */
@Getter
public final class JobFilter {

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final List<String> cityCodes;
    private final String education;
    private final String experience;
    private final Integer salaryMin;
    private final Integer salaryMax;
    private final String keyword;
    private final Integer skillId;
    private final String jobCategory;

    public JobFilter(LocalDate startDate, LocalDate endDate, List<String> cityCodes,
                     String education, String experience, Integer salaryMin, Integer salaryMax,
                     String keyword, Integer skillId, String jobCategory) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.cityCodes = cityCodes == null ? List.of() : List.copyOf(cityCodes);
        this.education = education;
        this.experience = experience;
        this.salaryMin = salaryMin;
        this.salaryMax = salaryMax;
        this.keyword = keyword;
        this.skillId = skillId;
        this.jobCategory = jobCategory;
    }

    /** 技能、关键词、学历、经验、薪资筛选无法命中预聚合表，必须走明细。 */
    public boolean detailOnly() {
        return education != null || experience != null || salaryMin != null
                || salaryMax != null || keyword != null || skillId != null;
    }
}
