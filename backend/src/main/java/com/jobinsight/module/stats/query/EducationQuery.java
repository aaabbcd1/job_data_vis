package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.EducationExperienceVO;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 学历与经验分布合并为一个接口，把首屏并发接口数压到 6 个。
 */
public class EducationQuery extends CachedStatQuery<EducationExperienceVO> {

    private final StatsMapper mapper;
    private final int ttl;

    public EducationQuery(StatsCacheService cache, StatsMapper mapper, int ttl) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
    }

    @Override
    protected String dimension() {
        return "education";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<EducationExperienceVO> resultType() {
        return EducationExperienceVO.class;
    }

    @Override
    protected EducationExperienceVO queryFromDetail(JobFilter filter) {
        long total = mapper.countJobs(filter);
        return new EducationExperienceVO(
                assemble(mapper.educationStats(filter), total),
                assemble(mapper.experienceStats(filter), total));
    }

    private List<EducationExperienceVO.NameCountVO> assemble(List<Map<String, Object>> rows, long total) {
        List<EducationExperienceVO.NameCountVO> list = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            long count = RowValues.toLong(row.get("cnt"));
            list.add(new EducationExperienceVO.NameCountVO(
                    RowValues.toStr(row.get("name")), count, RowValues.ratio(count, total)));
        }
        return list;
    }
}
