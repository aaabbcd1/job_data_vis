package com.jobinsight.module.stats.dto;

import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 筛选参数组（8 个统计接口共用）。非法或越界参数返回 40001，不静默忽略。
 */
@Data
public class JobFilterRequest {

    private static final Set<Integer> RANGE_ENUM = Set.of(7, 30, 90, 180);
    private static final Set<String> EDUCATION_ENUM = Set.of("不限", "大专", "本科", "硕士", "博士");
    private static final Set<String> EXPERIENCE_ENUM =
            Set.of("不限", "应届及以下", "1-3年", "3-5年", "5-10年", "10年以上");
    private static final Set<String> CATEGORY_ENUM =
            Set.of("算法", "数据", "后端", "前端", "测试", "运维", "产品", "设计", "运营", "其他");
    private static final int MAX_CITIES = 20;
    private static final int MAX_SPAN_DAYS = 365;

    private Integer range;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private String cities;
    private String education;
    private String experience;
    private Integer salaryMin;
    private Integer salaryMax;
    private String keyword;
    private Integer skillId;
    private String jobCategory;

    public JobFilter toFilter() {
        LocalDate[] dates = resolveDates();
        validateSalary();
        return new JobFilter(
                dates[0],
                dates[1],
                parseCities(),
                pickEnum(education, EDUCATION_ENUM, "education"),
                pickEnum(experience, EXPERIENCE_ENUM, "experience"),
                salaryMin,
                salaryMax,
                parseKeyword(),
                parseSkillId(),
                pickEnum(jobCategory, CATEGORY_ENUM, "jobCategory")
        );
    }

    private LocalDate[] resolveDates() {
        if (startDate != null || endDate != null) {
            if (startDate == null || endDate == null) {
                throw invalid("startDate 与 endDate 必须同时出现");
            }
            if (startDate.isAfter(endDate)) {
                throw invalid("startDate 不得晚于 endDate");
            }
            long span = ChronoUnit.DAYS.between(startDate, endDate);
            if (span > MAX_SPAN_DAYS) {
                throw invalid("时间跨度不得超过 365 天");
            }
            if (endDate.isAfter(LocalDate.now())) {
                throw invalid("endDate 不得晚于今天");
            }
            return new LocalDate[]{startDate, endDate};
        }
        int days = range == null ? 30 : range;
        if (!RANGE_ENUM.contains(days)) {
            throw invalid("range 仅支持 7/30/90/180");
        }
        LocalDate end = LocalDate.now();
        return new LocalDate[]{end.minusDays(days - 1L), end};
    }

    private List<String> parseCities() {
        if (cities == null || cities.isBlank()) {
            return List.of();
        }
        Set<String> set = new LinkedHashSet<>();
        Arrays.stream(cities.split(","))
                .map(String::trim)
                .filter(c -> !c.isEmpty())
                .forEach(set::add);
        if (set.size() > MAX_CITIES) {
            throw invalid("cities 最多 20 个");
        }
        return new ArrayList<>(set);
    }

    private String parseKeyword() {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > 32) {
            throw invalid("keyword 长度不得超过 32");
        }
        return trimmed;
    }

    private Integer parseSkillId() {
        if (skillId == null) {
            return null;
        }
        if (skillId <= 0) {
            throw invalid("skillId 必须为正整数");
        }
        return skillId;
    }

    private void validateSalary() {
        if (salaryMin != null && salaryMin < 0) {
            throw invalid("salaryMin 不得为负数");
        }
        if (salaryMax != null && salaryMax < 0) {
            throw invalid("salaryMax 不得为负数");
        }
        if (salaryMin != null && salaryMax != null && salaryMin > salaryMax) {
            throw invalid("salaryMin 不得大于 salaryMax");
        }
    }

    private String pickEnum(String value, Set<String> allowed, String field) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "不限".equals(trimmed) || "全部".equals(trimmed)) {
            return null;
        }
        if (!allowed.contains(trimmed)) {
            throw invalid(field + " 取值非法: " + trimmed);
        }
        return trimmed;
    }

    private BizException invalid(String message) {
        return new BizException(ResultCode.PARAM_INVALID, message);
    }
}
