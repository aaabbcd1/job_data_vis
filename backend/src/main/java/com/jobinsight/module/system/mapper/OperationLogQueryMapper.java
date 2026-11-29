package com.jobinsight.module.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface OperationLogQueryMapper {

    @Select("<script>SELECT id, trace_id AS traceId, operator, operator_ip AS operatorIp, action, "
            + "target, params, result, error_msg AS errorMsg, cost_ms AS costMs, created_at AS createdAt "
            + "FROM operation_log <where>"
            + "<if test='operator != null and operator != \"\"'>AND operator = #{operator}</if>"
            + "<if test='action != null and action != \"\"'>AND action = #{action}</if>"
            + "<if test='startDate != null'>AND created_at &gt;= #{startDate}</if>"
            + "<if test='endDate != null'>AND created_at &lt; DATE_ADD(#{endDate}, INTERVAL 1 DAY)</if>"
            + "</where> ORDER BY id DESC LIMIT #{offset}, #{limit}</script>")
    List<Map<String, Object>> page(@Param("operator") String operator,
                                   @Param("action") String action,
                                   @Param("startDate") LocalDate startDate,
                                   @Param("endDate") LocalDate endDate,
                                   @Param("offset") int offset,
                                   @Param("limit") int limit);

    @Select("<script>SELECT COUNT(*) FROM operation_log <where>"
            + "<if test='operator != null and operator != \"\"'>AND operator = #{operator}</if>"
            + "<if test='action != null and action != \"\"'>AND action = #{action}</if>"
            + "<if test='startDate != null'>AND created_at &gt;= #{startDate}</if>"
            + "<if test='endDate != null'>AND created_at &lt; DATE_ADD(#{endDate}, INTERVAL 1 DAY)</if>"
            + "</where></script>")
    long count(@Param("operator") String operator,
               @Param("action") String action,
               @Param("startDate") LocalDate startDate,
               @Param("endDate") LocalDate endDate);
}
