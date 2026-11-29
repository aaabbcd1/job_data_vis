package com.jobinsight.module.crawl;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.R;
import com.jobinsight.module.crawl.dto.CreateTaskReq;
import com.jobinsight.module.crawl.dto.TaskProgressVO;
import com.jobinsight.module.crawl.dto.UpdateConfigReq;
import com.jobinsight.module.crawl.entity.CrawlConfigEntity;
import com.jobinsight.module.crawl.entity.CrawlTaskEntity;
import com.jobinsight.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端采集任务与配置接口。全部要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/admin/crawl")
@PreAuthorize("hasRole('ADMIN')")
public class CrawlTaskController {

    private final CrawlTaskService crawlTaskService;

    public CrawlTaskController(CrawlTaskService crawlTaskService) {
        this.crawlTaskService = crawlTaskService;
    }

    @PostMapping("/tasks")
    public R<Map<String, Object>> create(@Valid @RequestBody CreateTaskReq req,
                                         @AuthenticationPrincipal LoginUser user,
                                         @RequestHeader(value = "Idempotency-Key", required = false)
                                         String idempotencyKey) {
        return R.ok(crawlTaskService.create(req, username(user), idempotencyKey));
    }

    @GetMapping("/tasks")
    public R<PageResult<CrawlTaskEntity>> list(@RequestParam(required = false) String status,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return R.ok(crawlTaskService.list(status, page, size));
    }

    @GetMapping("/tasks/{id}/progress")
    public R<TaskProgressVO> progress(@PathVariable Long id) {
        return R.ok(crawlTaskService.progress(id));
    }

    @PostMapping("/tasks/{id}/stop")
    public R<Map<String, Object>> stop(@PathVariable Long id,
                                       @AuthenticationPrincipal LoginUser user) {
        return R.ok(crawlTaskService.stop(id, username(user)));
    }

    @GetMapping("/configs")
    public R<PageResult<CrawlConfigEntity>> configs(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return R.ok(crawlTaskService.configs(page, size));
    }

    @PutMapping("/configs/{id}")
    public R<CrawlConfigEntity> updateConfig(@PathVariable Long id,
                                             @RequestBody UpdateConfigReq req,
                                             @AuthenticationPrincipal LoginUser user) {
        return R.ok(crawlTaskService.updateConfig(id, req, username(user)));
    }

    private String username(LoginUser user) {
        return user == null ? "unknown" : user.username();
    }
}
