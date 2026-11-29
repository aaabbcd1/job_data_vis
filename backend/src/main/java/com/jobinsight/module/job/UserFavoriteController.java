package com.jobinsight.module.job;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.R;
import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.module.job.dto.JobItemVO;
import com.jobinsight.security.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/user/favorites")
public class UserFavoriteController {

    private final JobService jobService;

    public UserFavoriteController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping("/{jobId}")
    public R<Map<String, Object>> add(@AuthenticationPrincipal LoginUser user, @PathVariable Long jobId) {
        requireLogin(user);
        jobService.favorite(user.id(), jobId, true);
        return R.ok(Map.of("favorited", true));
    }

    @DeleteMapping("/{jobId}")
    public R<Map<String, Object>> remove(@AuthenticationPrincipal LoginUser user, @PathVariable Long jobId) {
        requireLogin(user);
        jobService.favorite(user.id(), jobId, false);
        return R.ok(Map.of("favorited", false));
    }

    @GetMapping
    public R<PageResult<JobItemVO>> list(@AuthenticationPrincipal LoginUser user,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        requireLogin(user);
        return R.ok(jobService.favorites(user.id(), page, size));
    }

    private void requireLogin(LoginUser user) {
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
    }
}
