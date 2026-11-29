package com.jobinsight.module.stats.query;

import com.jobinsight.module.stats.StatsCacheService;
import com.jobinsight.module.stats.dto.JobFilter;
import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.stats.support.RowValues;
import com.jobinsight.module.stats.vo.SkillsVO;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技能热度：ratio = 命中该技能的职位数 / 筛选后职位总数（不是出现次数）。
 * 技能维度不参与预聚合，固定走明细。
 */
public class SkillsQuery extends CachedStatQuery<SkillsVO> {

    private final StatsMapper mapper;
    private final int ttl;
    private final int topN;

    public SkillsQuery(StatsCacheService cache, StatsMapper mapper, int ttl, int topN) {
        super(cache);
        this.mapper = mapper;
        this.ttl = ttl;
        this.topN = topN;
    }

    @Override
    protected String dimension() {
        return "skills";
    }

    @Override
    protected int ttlSeconds() {
        return ttl;
    }

    @Override
    protected Class<SkillsVO> resultType() {
        return SkillsVO.class;
    }

    @Override
    protected String cacheKey(JobFilter filter) {
        return super.cacheKey(filter) + ":t" + topN;
    }

    @Override
    protected SkillsVO queryFromDetail(JobFilter filter) {
        long totalJobs = mapper.countJobs(filter);
        List<Map<String, Object>> rows = mapper.skillStats(filter, topN);
        List<Integer> ids = rows.stream()
                .map(row -> RowValues.toInt(row.get("skillId")))
                .filter(id -> id != null)
                .toList();
        Map<Integer, Integer> medians = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Map<String, Object> row : mapper.skillMedians(filter, ids)) {
                medians.put(RowValues.toInt(row.get("skillId")),
                        RowValues.toInt(row.get("salaryMedian")));
            }
        }
        List<SkillsVO.SkillItemVO> skills = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            long count = RowValues.toLong(row.get("cnt"));
            Integer skillId = RowValues.toInt(row.get("skillId"));
            skills.add(new SkillsVO.SkillItemVO(
                    skillId,
                    RowValues.toStr(row.get("name")),
                    RowValues.toStr(row.get("category")),
                    count,
                    RowValues.ratio(count, totalJobs),
                    medians.get(skillId)));
        }
        return new SkillsVO(skills, totalJobs);
    }
}
