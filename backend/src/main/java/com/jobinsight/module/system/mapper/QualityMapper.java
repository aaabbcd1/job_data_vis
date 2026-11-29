package com.jobinsight.module.system.mapper;

import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface QualityMapper {

    @Select("SELECT COUNT(*) FROM job_info WHERE status = 1")
    long total();

    @Select("SELECT COUNT(*) FROM job_info WHERE status = 1 AND DATE(first_crawl_time) = CURDATE()")
    long todayNew();

    @Select("SELECT COUNT(*) FROM job_info WHERE status = 1 "
            + "AND DATE(first_crawl_time) = DATE_SUB(CURDATE(), INTERVAL 1 DAY)")
    long yesterdayNew();

    @Select("SELECT COUNT(*) FROM (SELECT content_hash FROM job_info WHERE status = 1 "
            + "AND content_hash IS NOT NULL GROUP BY content_hash HAVING COUNT(*) > 1) t")
    long duplicateGroups();

    @Select("SELECT COALESCE(SUM(title = '' OR company_name = '' OR city_code IS NULL "
            + "OR (salary_unknown = 0 AND salary_median IS NULL)), 0) FROM job_info WHERE status = 1")
    long incompleteRows();

    @Select("SELECT COUNT(*) FROM job_raw WHERE crawl_time >= NOW() - INTERVAL 7 DAY")
    long rawTotal();

    @Select("SELECT COUNT(*) FROM job_raw WHERE parse_status = 'FAIL' "
            + "AND crawl_time >= NOW() - INTERVAL 7 DAY")
    long rawFail();

    @Select("SELECT MAX(first_crawl_time) FROM job_info WHERE status = 1")
    LocalDateTime latestCrawlTime();
}
