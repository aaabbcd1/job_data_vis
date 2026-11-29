package com.jobinsight.module.system.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface OperationLogMapper {

    @Insert("INSERT INTO operation_log (trace_id, operator, operator_ip, action, target, params, "
            + "result, error_msg, cost_ms) VALUES (#{traceId}, #{operator}, #{operatorIp}, #{action}, "
            + "#{target}, #{params}, #{result}, #{errorMsg}, #{costMs})")
    int insert(@Param("traceId") String traceId,
               @Param("operator") String operator,
               @Param("operatorIp") String operatorIp,
               @Param("action") String action,
               @Param("target") String target,
               @Param("params") String params,
               @Param("result") String result,
               @Param("errorMsg") String errorMsg,
               @Param("costMs") Integer costMs);
}
