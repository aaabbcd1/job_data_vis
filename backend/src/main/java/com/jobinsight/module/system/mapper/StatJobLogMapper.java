package com.jobinsight.module.system.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

public interface StatJobLogMapper {

    @Insert("INSERT INTO stat_job_log (job_name, stat_date, status, cost_ms, error_msg) "
            + "VALUES (#{jobName}, #{statDate}, #{status}, #{costMs}, #{errorMsg})")
    int insert(@Param("jobName") String jobName,
               @Param("statDate") LocalDate statDate,
               @Param("status") String status,
               @Param("costMs") Integer costMs,
               @Param("errorMsg") String errorMsg);
}
