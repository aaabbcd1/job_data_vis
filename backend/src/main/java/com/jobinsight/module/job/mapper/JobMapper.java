package com.jobinsight.module.job.mapper;

import com.jobinsight.module.job.dto.JobQuery;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface JobMapper {

    List<Map<String, Object>> search(@Param("q") JobQuery query,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    long countSearch(@Param("q") JobQuery query);

    Map<String, Object> findById(@Param("id") Long id);

    List<Map<String, Object>> findSkillsByJobIds(@Param("ids") List<Long> ids);

    List<String> findSkillNames(@Param("jobId") Long jobId);

    int softDelete(@Param("id") Long id);

    int batchSoftDelete(@Param("ids") List<Long> ids);

    List<Map<String, Object>> exportRows(@Param("q") JobQuery query, @Param("limit") int limit);

    int deleteFavorite(@Param("userId") Long userId, @Param("jobId") Long jobId);

    int insertFavorite(@Param("userId") Long userId, @Param("jobId") Long jobId);

    List<Map<String, Object>> listFavorites(@Param("userId") Long userId,
                                            @Param("offset") int offset,
                                            @Param("limit") int limit);

    long countFavorites(@Param("userId") Long userId);
}
