package com.jobinsight.module.system.vo;

import java.time.LocalDateTime;

public record QualityOverviewVO(
        long total,
        long todayNew,
        long yesterdayNew,
        double dayOverDay,
        double duplicateRate,
        double cleanFailRate,
        double fieldCompleteRate,
        LocalDateTime latestCrawlTime
) {
}
