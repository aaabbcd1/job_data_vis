package com.jobinsight.module.job.dto;

import lombok.Data;

import java.util.Set;

/**
 * 职位检索参数。分页 size 超限截断不报错（接口契约 3）。
 */
@Data
public class JobQuery {

    private static final int MAX_SIZE = 100;
    private static final Set<String> SORT_ENUM = Set.of("newest", "salaryDesc", "salaryAsc");

    private Integer page = 1;
    private Integer size = 20;
    private String keyword;
    private String cityCode;
    private String education;
    private String experience;
    private String category;
    private Integer salaryMin;
    private Integer salaryMax;
    private Integer skillId;
    private String sort = "newest";

    public int safePage() {
        return page == null || page < 1 ? 1 : page;
    }

    public int safeSize() {
        if (size == null || size < 1) {
            return 20;
        }
        return Math.min(size, MAX_SIZE);
    }

    public String safeSort() {
        return sort == null || !SORT_ENUM.contains(sort) ? "newest" : sort;
    }

    public int offset() {
        return (safePage() - 1) * safeSize();
    }

    public String keywordOrNull() {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }

    public String cityOrNull() {
        return cityCode == null || cityCode.isBlank() ? null : cityCode.trim();
    }

    public String educationOrNull() {
        return education == null || education.isBlank() ? null : education.trim();
    }

    public String experienceOrNull() {
        return experience == null || experience.isBlank() ? null : experience.trim();
    }

    public String categoryOrNull() {
        return category == null || category.isBlank() ? null : category.trim();
    }
}
