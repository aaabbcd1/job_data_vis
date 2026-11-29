package com.jobinsight.module.crawl.mapper;

import com.jobinsight.module.crawl.entity.CrawlConfigEntity;
import com.jobinsight.module.crawl.entity.CrawlTaskEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CrawlMapper {

    @Insert("INSERT INTO crawl_task (task_no, config_id, source, trigger_type, trigger_by, status) "
            + "VALUES (#{taskNo}, #{configId}, #{source}, #{triggerType}, #{triggerBy}, 'PENDING')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTask(CrawlTaskEntity task);

    @Select("SELECT id, task_no, config_id, source, trigger_type, trigger_by, status, start_time, "
            + "end_time, page_total, page_done, fetched_count, saved_count, fail_count, error_msg, "
            + "heartbeat_time, created_at FROM crawl_task WHERE id = #{id}")
    CrawlTaskEntity findTask(@Param("id") Long id);

    @Select("SELECT id, task_no, config_id, source, trigger_type, trigger_by, status, start_time, "
            + "end_time, page_total, page_done, fetched_count, saved_count, fail_count, error_msg, "
            + "heartbeat_time, created_at FROM crawl_task WHERE id = #{id} FOR UPDATE")
    CrawlTaskEntity lockTask(@Param("id") Long id);

    @Select("<script>SELECT id, task_no, config_id, source, trigger_type, trigger_by, status, "
            + "start_time, end_time, page_total, page_done, fetched_count, saved_count, fail_count, "
            + "error_msg, heartbeat_time, created_at FROM crawl_task "
            + "<where><if test='status != null and status != \"\"'>status = #{status}</if></where> "
            + "ORDER BY id DESC LIMIT #{offset}, #{limit}</script>")
    List<CrawlTaskEntity> listTasks(@Param("status") String status,
                                    @Param("offset") int offset,
                                    @Param("limit") int limit);

    @Select("<script>SELECT COUNT(*) FROM crawl_task "
            + "<where><if test='status != null and status != \"\"'>status = #{status}</if></where></script>")
    long countTasks(@Param("status") String status);

    @Update("UPDATE crawl_task SET status = #{status}, end_time = NOW(), error_msg = #{errorMsg} "
            + "WHERE id = #{id} AND status IN ('PENDING','RUNNING')")
    int forceStop(@Param("id") Long id, @Param("status") String status,
                  @Param("errorMsg") String errorMsg);

    @Select("SELECT COUNT(*) FROM crawl_task WHERE config_id = #{configId} "
            + "AND status IN ('PENDING','RUNNING')")
    int countActiveByConfig(@Param("configId") Long configId);

    @Select("SELECT id, source, keyword, city_code, salary_min, salary_max, max_page, cron_expr, "
            + "enabled, created_at, updated_at FROM crawl_config WHERE id = #{id}")
    CrawlConfigEntity findConfig(@Param("id") Long id);

    @Select("SELECT id, source, keyword, city_code, salary_min, salary_max, max_page, cron_expr, "
            + "enabled, created_at, updated_at FROM crawl_config ORDER BY id LIMIT #{offset}, #{limit}")
    List<CrawlConfigEntity> listConfigs(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM crawl_config")
    long countConfigs();

    @Select("SELECT id, source, keyword, city_code, salary_min, salary_max, max_page, cron_expr, "
            + "enabled FROM crawl_config WHERE enabled = 1 ORDER BY id")
    List<CrawlConfigEntity> enabledConfigs();

    @Insert("INSERT INTO crawl_config (source, keyword, city_code, max_page, cron_expr, enabled) "
            + "VALUES (#{source}, #{keyword}, #{cityCode}, #{maxPage}, #{cronExpr}, #{enabled})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertConfig(CrawlConfigEntity config);

    @Update("UPDATE crawl_config SET keyword = #{keyword}, city_code = #{cityCode}, "
            + "max_page = #{maxPage}, cron_expr = #{cronExpr}, enabled = #{enabled} WHERE id = #{id}")
    int updateConfig(CrawlConfigEntity config);
}
