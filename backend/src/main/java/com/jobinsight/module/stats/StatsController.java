package com.jobinsight.module.stats;

import com.jobinsight.common.api.R;
import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.dto.JobFilterRequest;
import com.jobinsight.module.stats.vo.CategoryVO;
import com.jobinsight.module.stats.vo.CityCompareVO;
import com.jobinsight.module.stats.vo.EducationExperienceVO;
import com.jobinsight.module.stats.vo.OverviewVO;
import com.jobinsight.module.stats.vo.SalaryDistributionVO;
import com.jobinsight.module.stats.vo.SalaryFactorVO;
import com.jobinsight.module.stats.vo.SkillsVO;
import com.jobinsight.module.stats.vo.TrendVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 只读统计接口，匿名可访问。筛选参数组统一由 JobFilterRequest 绑定与校验。
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private static final int MIN_TOP = 1;
    private static final int MAX_TOP = 20;

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public R<OverviewVO> overview(@ModelAttribute JobFilterRequest req) {
        return R.ok(statsService.overview(req.toFilter()));
    }

    @GetMapping("/salary")
    public R<SalaryDistributionVO> salary(@ModelAttribute JobFilterRequest req) {
        return R.ok(statsService.salaryDistribution(req.toFilter()));
    }

    @GetMapping("/city")
    public R<CityCompareVO> city(@ModelAttribute JobFilterRequest req,
                                 @RequestParam(defaultValue = "10") int top) {
        return R.ok(statsService.cityCompare(req.toFilter(), checkTop(top)));
    }

    @GetMapping("/skills")
    public R<SkillsVO> skills(@ModelAttribute JobFilterRequest req,
                              @RequestParam(defaultValue = "20") int top) {
        return R.ok(statsService.skillTop(req.toFilter(), checkTop(top)));
    }

    @GetMapping("/education")
    public R<EducationExperienceVO> education(@ModelAttribute JobFilterRequest req) {
        return R.ok(statsService.eduExpDistribution(req.toFilter()));
    }

    @GetMapping("/category")
    public R<CategoryVO> category(@ModelAttribute JobFilterRequest req) {
        return R.ok(statsService.categoryStructure(req.toFilter()));
    }

    @GetMapping("/trend")
    public R<TrendVO> trend(@ModelAttribute JobFilterRequest req) {
        JobFilter filter = req.toFilter();
        return R.ok(statsService.trend(filter));
    }

    @GetMapping("/salary-factor")
    public R<SalaryFactorVO> salaryFactor(@ModelAttribute JobFilterRequest req,
                                          @RequestParam(defaultValue = "experience") String dimension) {
        return R.ok(statsService.salaryFactor(req.toFilter(), dimension));
    }

    private int checkTop(int top) {
        if (top < MIN_TOP || top > MAX_TOP) {
            throw new BizException(ResultCode.PARAM_INVALID, "top 取值范围为 1-20");
        }
        return top;
    }
}
