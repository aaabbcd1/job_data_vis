package com.jobinsight.module.system;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.R;
import com.jobinsight.module.system.mapper.OperationLogQueryMapper;
import com.jobinsight.module.system.vo.QualityOverviewVO;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 质量看板与审计日志。
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class SystemAdminController {

    private final QualityService qualityService;
    private final OperationLogQueryMapper logMapper;

    public SystemAdminController(QualityService qualityService, OperationLogQueryMapper logMapper) {
        this.qualityService = qualityService;
        this.logMapper = logMapper;
    }

    @GetMapping("/quality/overview")
    public R<QualityOverviewVO> quality() {
        return R.ok(qualityService.overview());
    }

    @GetMapping("/logs")
    public R<PageResult<Map<String, Object>>> logs(
            @RequestParam(required = false) String operator,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = logMapper.count(operator, action, startDate, endDate);
        List<Map<String, Object>> list = total == 0 ? List.of()
                : logMapper.page(operator, action, startDate, endDate,
                (safePage - 1) * safeSize, safeSize);
        return R.ok(PageResult.of(total, safePage, safeSize, list));
    }
}
