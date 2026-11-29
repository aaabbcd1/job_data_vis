package com.jobinsight.module.stats.mapper;

import com.jobinsight.module.stats.dto.JobFilter;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 统计查询。所有聚合查询必须能说明命中设计文档 6.4 的索引。
 */
public interface StatsMapper {

    long countJobs(@Param("f") JobFilter f);

    long countNewToday(@Param("f") JobFilter f);

    Integer salaryMedian(@Param("f") JobFilter f);

    long countCities(@Param("f") JobFilter f);

    long countCompanies(@Param("f") JobFilter f);

    Map<String, Object> topSkill(@Param("f") JobFilter f);

    List<Map<String, Object>> salaryBuckets(@Param("f") JobFilter f);

    long countSalaryUnknown(@Param("f") JobFilter f);

    List<Map<String, Object>> cityStats(@Param("f") JobFilter f, @Param("limit") int limit);

    List<Map<String, Object>> cityMedians(@Param("f") JobFilter f);

    List<Map<String, Object>> categoryStats(@Param("f") JobFilter f);

    List<Map<String, Object>> categoryMedians(@Param("f") JobFilter f);

    List<Map<String, Object>> skillStats(@Param("f") JobFilter f, @Param("limit") int limit);

    List<Map<String, Object>> skillMedians(@Param("f") JobFilter f,
                                           @Param("skillIds") List<Integer> skillIds);

    List<Map<String, Object>> educationStats(@Param("f") JobFilter f);

    List<Map<String, Object>> experienceStats(@Param("f") JobFilter f);

    List<Map<String, Object>> trendCounts(@Param("f") JobFilter f);

    List<Map<String, Object>> trendMedians(@Param("f") JobFilter f);

    List<Map<String, Object>> factorStats(@Param("f") JobFilter f,
                                          @Param("dimension") String dimension);

    LocalDateTime lastSuccessEndTime();

    LocalDate maxAggregateDate();

    LocalDate minAggregateDate();

    // ---------- 预聚合路径 ----------
    Long aggregateTotal(@Param("f") JobFilter f);

    List<Map<String, Object>> aggregateCityStats(@Param("f") JobFilter f,
                                                 @Param("limit") int limit);

    List<Map<String, Object>> aggregateCategoryStats(@Param("f") JobFilter f);

    List<Map<String, Object>> aggregateTrendCounts(@Param("f") JobFilter f);

    List<Map<String, Object>> aggregateTrendMedians(@Param("f") JobFilter f);

    // ---------- 预聚合任务 ----------
    int deleteDailyStat(@Param("date") LocalDate date);

    List<Map<String, Object>> selectDailyAggregate(@Param("date") LocalDate date);

    int batchInsertDailyStat(@Param("rows") List<Map<String, Object>> rows);
}
