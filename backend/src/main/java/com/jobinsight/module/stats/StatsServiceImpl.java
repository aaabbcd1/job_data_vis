package com.jobinsight.module.stats;

import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.config.CacheProperties;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.query.CachedStatQuery;
import com.jobinsight.module.stats.query.CategoryQuery;
import com.jobinsight.module.stats.query.CityQuery;
import com.jobinsight.module.stats.query.EducationQuery;
import com.jobinsight.module.stats.query.FactorQuery;
import com.jobinsight.module.stats.query.OverviewQuery;
import com.jobinsight.module.stats.query.SalaryQuery;
import com.jobinsight.module.stats.query.SkillsQuery;
import com.jobinsight.module.stats.query.TrendQuery;
import com.jobinsight.module.stats.vo.CategoryVO;
import com.jobinsight.module.stats.vo.CityCompareVO;
import com.jobinsight.module.stats.vo.EducationExperienceVO;
import com.jobinsight.module.stats.vo.OverviewVO;
import com.jobinsight.module.stats.vo.SalaryDistributionVO;
import com.jobinsight.module.stats.vo.SalaryFactorVO;
import com.jobinsight.module.stats.vo.SkillsVO;
import com.jobinsight.module.stats.vo.TrendVO;
import org.springframework.stereotype.Service;

/**
 * 统计服务：所有查询必须走 CachedStatQuery 模板（缓存 -> 预聚合 -> 明细兜底）。
 */
@Service
public class StatsServiceImpl implements StatsService {

    private final StatsMapper mapper;
    private final StatsCacheService cache;
    private final CacheProperties props;
    private final CachedStatQuery<OverviewVO> overviewQuery;
    private final CachedStatQuery<SalaryDistributionVO> salaryQuery;
    private final CachedStatQuery<EducationExperienceVO> educationQuery;
    private final CachedStatQuery<TrendVO> trendQuery;

    public StatsServiceImpl(StatsMapper mapper, StatsCacheService cache, CacheProperties props) {
        this.mapper = mapper;
        this.cache = cache;
        this.props = props;
        this.overviewQuery = new OverviewQuery(cache, mapper, props.getOverviewTtl());
        this.salaryQuery = new SalaryQuery(cache, mapper, props.getSalaryTtl());
        this.educationQuery = new EducationQuery(cache, mapper, props.getEduTtl());
        this.trendQuery = new TrendQuery(cache, mapper, props.getTrendTtl());
    }

    @Override
    public OverviewVO overview(JobFilter filter) {
        return overviewQuery.execute(filter);
    }

    @Override
    public SalaryDistributionVO salaryDistribution(JobFilter filter) {
        return salaryQuery.execute(filter);
    }

    @Override
    public CityCompareVO cityCompare(JobFilter filter, int topN) {
        return new CityQuery(cache, mapper, props.getCityTtl(), topN).execute(filter);
    }

    @Override
    public SkillsVO skillTop(JobFilter filter, int topN) {
        return new SkillsQuery(cache, mapper, props.getSkillTtl(), topN).execute(filter);
    }

    @Override
    public EducationExperienceVO eduExpDistribution(JobFilter filter) {
        return educationQuery.execute(filter);
    }

    @Override
    public CategoryVO categoryStructure(JobFilter filter) {
        return new CategoryQuery(cache, mapper, props.getCategoryTtl()).execute(filter);
    }

    @Override
    public TrendVO trend(JobFilter filter) {
        return trendQuery.execute(filter);
    }

    @Override
    public SalaryFactorVO salaryFactor(JobFilter filter, String dimension) {
        String dim = dimension == null ? "experience" : dimension.trim();
        if (!"experience".equals(dim) && !"education".equals(dim)) {
            throw new BizException(ResultCode.PARAM_INVALID, "dimension 仅支持 experience/education");
        }
        return new FactorQuery(cache, mapper, props.getFactorTtl(), dim).execute(filter);
    }
}
