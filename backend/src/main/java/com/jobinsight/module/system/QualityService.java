package com.jobinsight.module.system;

import com.jobinsight.module.system.mapper.QualityMapper;
import com.jobinsight.module.system.vo.QualityOverviewVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 质量看板：今日新增、环比、重复率、清洗失败率、字段完整率。
 */
@Service
public class QualityService {

    private final QualityMapper qualityMapper;

    public QualityService(QualityMapper qualityMapper) {
        this.qualityMapper = qualityMapper;
    }

    public QualityOverviewVO overview() {
        long total = qualityMapper.total();
        long today = qualityMapper.todayNew();
        long yesterday = qualityMapper.yesterdayNew();
        long duplicateGroups = qualityMapper.duplicateGroups();
        long incomplete = qualityMapper.incompleteRows();
        long rawTotal = qualityMapper.rawTotal();
        long rawFail = qualityMapper.rawFail();

        return new QualityOverviewVO(
                total,
                today,
                yesterday,
                rate(today - yesterday, yesterday),
                rate(duplicateGroups, total),
                rate(rawFail, rawTotal),
                total == 0 ? 1.0 : 1 - rate(incomplete, total),
                qualityMapper.latestCrawlTime());
    }

    private double rate(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf((double) part / total).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
