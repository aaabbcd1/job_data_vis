package com.jobinsight.module.job.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record JobItemVO(
        Long id,
        String title,
        String companyName,
        String cityName,
        String district,
        Integer salaryMin,
        Integer salaryMax,
        String salaryText,
        String education,
        String experience,
        String jobCategory,
        List<String> skills,
        LocalDate publishDate,
        LocalDateTime firstCrawlTime
) {
}
