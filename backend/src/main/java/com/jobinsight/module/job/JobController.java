package com.jobinsight.module.job;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.R;
import com.jobinsight.module.job.dto.JobDetailVO;
import com.jobinsight.module.job.dto.JobItemVO;
import com.jobinsight.module.job.dto.JobQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 职位检索，匿名可访问。
 */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public R<PageResult<JobItemVO>> search(@ModelAttribute JobQuery query) {
        return R.ok(jobService.search(query));
    }

    @GetMapping("/{id}")
    public R<JobDetailVO> detail(@PathVariable Long id) {
        return R.ok(jobService.detail(id));
    }
}
