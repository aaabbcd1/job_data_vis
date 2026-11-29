package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.OverviewVO;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 指标卡：总量、今日新增、薪资中位数、覆盖城市、公司数、Top 技能。
 * 公司数无法由 daily_stat 还原，固定走明细。
 */
public class OverviewQuery extends CachedStatQuery<OverviewVO> {

    private final StatsMapper mapper;
    private final int ttl;

    public OverviewQuery(StatsCacheService cache, StatsMapper mapper, int ttl) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    protected String dimension() {
        return "overview";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<OverviewVO> resultType() {
        return OverviewVO.class;
    }

    @Override
    protected OverviewVO queryFromDetail(JobFilter filter) {
        long total = mapper.countJobs(filter);
        Map<String, Object> top = RowValues.emptyIfNull(mapper.topSkill(filter));
        OverviewVO.TopSkillVO topSkill = null;
        if (top.get("skillId") != null) {
            long count = RowValues.toLong(top.get("cnt"));
            topSkill = new OverviewVO.TopSkillVO(
                    RowValues.toInt(top.get("skillId")),
                    RowValues.toStr(top.get("name")),
                    RowValues.ratio(count, total));
        }
        LocalDateTime updatedAt = mapper.lastSuccessEndTime();
        return new OverviewVO(
                total,
                mapper.countNewToday(filter),
                mapper.salaryMedian(filter),
                mapper.countCities(filter),
                mapper.countCompanies(filter),
                topSkill,
                updatedAt);
    }
}
