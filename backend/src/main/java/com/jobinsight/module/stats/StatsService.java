package com.jobinsight.module.stats;

import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.vo.CategoryVO;
import com.jobinsight.module.stats.vo.CityCompareVO;
import com.jobinsight.module.stats.vo.EducationExperienceVO;
import com.jobinsight.module.stats.vo.OverviewVO;
import com.jobinsight.module.stats.vo.SalaryDistributionVO;
import com.jobinsight.module.stats.vo.SalaryFactorVO;
import com.jobinsight.module.stats.vo.SkillsVO;
import com.jobinsight.module.stats.vo.TrendVO;

public interface StatsService {

    OverviewVO overview(JobFilter filter);

    SalaryDistributionVO salaryDistribution(JobFilter filter);

    CityCompareVO cityCompare(JobFilter filter, int topN);

    SkillsVO skillTop(JobFilter filter, int topN);

    EducationExperienceVO eduExpDistribution(JobFilter filter);

    CategoryVO categoryStructure(JobFilter filter);

    TrendVO trend(JobFilter filter);

    SalaryFactorVO salaryFactor(JobFilter filter, String dimension);
}
