package com.jobinsight.module.job.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record JobDetailVO(
        Long id,
        String title,
        String companyName,
        String companySize,
        String industry,
        String cityName,
        String district,
        Integer salaryMin,
        Integer salaryMax,
        Integer salaryMedian,
        String salaryText,
        Integer salaryMonths,
        boolean salaryUnknown,
        String education,
        String experience,
        String jobCategory,
        String description,
        List<String> skills,
        LocalDate publishDate,
        LocalDateTime firstCrawlTime,
        LocalDateTime lastCrawlTime
) {
}
