package com.jobinsight.module.stats;

import com.jobinsight.module.stats.mapper.StatsMapper;
import com.jobinsight.module.system.mapper.StatJobLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 预聚合：按「日期 × 城市 × 类别」幂等重算，先删后插，不做累加。
 * 每日 03:00 全量补算，每小时补算昨日与今日。
 */
@Component
public class PreAggregateJob implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PreAggregateJob.class);
    private static final String JOB_NAME = "PRE_AGGREGATE";

    private final StatsMapper statsMapper;
    private final StatJobLogMapper jobLogMapper;
    private final StatsCacheService cacheService;
    private final TransactionTemplate transactionTemplate;
    private final ThreadPoolTaskExecutor statExecutor;
    private final int backfillDays;

    public PreAggregateJob(StatsMapper statsMapper,
                           StatJobLogMapper jobLogMapper,
                           StatsCacheService cacheService,
                           TransactionTemplate transactionTemplate,
                           @org.springframework.beans.factory.annotation.Qualifier("statExecutor")
                           ThreadPoolTaskExecutor statExecutor,
                           @Value("${jobinsight.preagg.backfill-days:30}") int backfillDays) {
        this.statsMapper = statsMapper;
        this.jobLogMapper = jobLogMapper;
        this.cacheService = cacheService;
        this.transactionTemplate = transactionTemplate;
        this.statExecutor = statExecutor;
        this.backfillDays = backfillDays;
    }

    /** 每日全量补算最近 N 天，保证预聚合覆盖常规 30 天筛选。 */
    @Scheduled(cron = "${jobinsight.preagg.cron}")
    public void daily() {
        aggregateRange(LocalDate.now().minusDays(backfillDays - 1L), LocalDate.now());
    }

    @Scheduled(cron = "0 5 * * * *")
    public void hourly() {
        aggregateRange(LocalDate.now().minusDays(1), LocalDate.now());
    }

    @Override
    public void run(ApplicationArguments args) {
        statExecutor.execute(() -> {
            try {
                aggregateRange(LocalDate.now().minusDays(backfillDays - 1L), LocalDate.now());
            } catch (Exception ex) {
                log.error("启动预聚合失败: {}", ex.getMessage(), ex);
            }
        });
    }

    public int aggregateRange(LocalDate start, LocalDate end) {
        int total = 0;
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            total += aggregate(cursor);
            cursor = cursor.plusDays(1);
        }
        cacheService.evictAll();
        return total;
    }

    public int aggregate(LocalDate date) {
        long start = System.currentTimeMillis();
        try {
            Integer rows = transactionTemplate.execute(status -> {
                statsMapper.deleteDailyStat(date);
                List<Map<String, Object>> data = statsMapper.selectDailyAggregate(date);
                for (Map<String, Object> row : data) {
                    row.put("statDate", date);
                }
                if (!data.isEmpty()) {
                    statsMapper.batchInsertDailyStat(data);
                }
                return data.size();
            });
            int count = rows == null ? 0 : rows;
            jobLogMapper.insert(JOB_NAME, date, "SUCCESS",
                    (int) (System.currentTimeMillis() - start), null);
            log.info("预聚合完成 date={} groups={} cost={}ms", date, count,
                    System.currentTimeMillis() - start);
            return count;
        } catch (Exception ex) {
            jobLogMapper.insert(JOB_NAME, date, "FAILED",
                    (int) (System.currentTimeMillis() - start), truncate(ex.getMessage()));
            log.error("预聚合失败 date={}: {}", date, ex.getMessage(), ex);
            return 0;
        }
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
