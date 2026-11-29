package com.jobinsight.module.job;

import com.jobinsight.common.api.R;
import com.jobinsight.common.util.FilterHashUtil;
import com.jobinsight.module.job.dto.JobQuery;
import com.jobinsight.module.system.mapper.OperationLogMapper;
import com.jobinsight.security.LoginUser;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 后台职位管理：软删除与导出。类级 @PreAuthorize 与路径规则双保险。
 */
@RestController
@RequestMapping("/api/admin/jobs")
@PreAuthorize("hasRole('ADMIN')")
public class JobAdminController {

    private final JobService jobService;
    private final OperationLogMapper operationLogMapper;

    public JobAdminController(JobService jobService, OperationLogMapper operationLogMapper) {
        this.jobService = jobService;
        this.operationLogMapper = operationLogMapper;
    }

    @DeleteMapping("/{id}")
    public R<Map<String, Object>> delete(@PathVariable Long id,
                                         @AuthenticationPrincipal LoginUser user) {
        int affected = jobService.softDelete(id);
        audit(user, "JOB_DELETE", "job:" + id, "affected=" + affected, System.currentTimeMillis());
        return R.ok(Map.of("affected", affected));
    }

    @PostMapping("/batch-delete")
    public R<Map<String, Object>> batchDelete(@RequestBody Map<String, List<Long>> body,
                                              @AuthenticationPrincipal LoginUser user) {
        int affected = jobService.batchDelete(body.get("ids"));
        audit(user, "JOB_BATCH_DELETE", "job_info", "affected=" + affected, System.currentTimeMillis());
        return R.ok(Map.of("affected", affected));
    }

    @GetMapping("/export")
    public void export(@ModelAttribute JobQuery query, HttpServletResponse response,
                       @AuthenticationPrincipal LoginUser user) throws IOException {
        long start = System.currentTimeMillis();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String hash = FilterHashUtil.md5Hex(query.toString()).substring(0, 8);
        String filename = "jobs_" + hash + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
        response.setHeader("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
        int rows = jobService.export(query, response.getOutputStream());
        audit(user, "JOB_EXPORT", "job_info", "rows=" + rows, start);
    }

    private void audit(LoginUser user, String action, String target, String params, long start) {
        try {
            operationLogMapper.insert(MDC.get("traceId"),
                    user == null ? "unknown" : user.username(), "internal", action, target,
                    params, "SUCCESS", null, (int) (System.currentTimeMillis() - start));
        } catch (Exception ignored) {
            // 审计失败不影响主流程
        }
    }
}
