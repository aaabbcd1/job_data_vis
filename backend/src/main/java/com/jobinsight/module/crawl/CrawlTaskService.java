package com.jobinsight.module.crawl;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.module.crawl.dto.CreateTaskReq;
import com.jobinsight.module.crawl.dto.TaskProgressVO;
import com.jobinsight.module.crawl.dto.UpdateConfigReq;
import com.jobinsight.module.crawl.entity.CrawlConfigEntity;
import com.jobinsight.module.crawl.entity.CrawlTaskEntity;
import com.jobinsight.module.crawl.mapper.CrawlMapper;
import com.jobinsight.module.system.mapper.OperationLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * 任务编排：只负责投递与状态查询，不执行抓取、不解析 HTML。
 * 跨进程只经 Redis 队列/进度/取消标志与 MySQL crawl_task。
 */
@Service
public class CrawlTaskService {

    private static final Logger log = LoggerFactory.getLogger(CrawlTaskService.class);
    private static final String QUEUE_KEY = "crawl:queue";
    private static final String PROGRESS_KEY = "crawl:task:";
    private static final String CANCEL_KEY = "crawl:cancel:";
    private static final Duration CANCEL_TTL = Duration.ofHours(2);
    private static final Duration IDEM_TTL = Duration.ofSeconds(30);
    private static final Pattern CRON_PATTERN = Pattern.compile(
            "^\\*|\\*/\\d+|\\d+(-\\d+)?(,\\d+(-\\d+)?)*$");
    private static final DateTimeFormatter TASK_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CrawlMapper crawlMapper;
    private final StringRedisTemplate redis;
    private final OperationLogMapper operationLogMapper;

    public CrawlTaskService(CrawlMapper crawlMapper, StringRedisTemplate redis,
                            OperationLogMapper operationLogMapper) {
        this.crawlMapper = crawlMapper;
        this.redis = redis;
        this.operationLogMapper = operationLogMapper;
    }

    @Transactional
    public Map<String, Object> create(CreateTaskReq req, String username, String idempotencyKey) {
        long start = System.currentTimeMillis();
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            String cached = redis.opsForValue().get("crawl:idem:" + idempotencyKey);
            if (cached != null) {
                CrawlTaskEntity exists = crawlMapper.findTask(Long.valueOf(cached));
                if (exists != null) {
                    return Map.of("taskId", exists.getId(), "taskNo", exists.getTaskNo());
                }
            }
        }

        CrawlConfigEntity config = resolveConfig(req);
        if (crawlMapper.countActiveByConfig(config.getId()) > 0) {
            throw new BizException(ResultCode.CONFLICT, "该配置已有进行中的任务");
        }

        CrawlTaskEntity task = new CrawlTaskEntity();
        task.setTaskNo("T" + LocalDateTime.now().format(TASK_NO_FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        task.setConfigId(config.getId());
        task.setSource(config.getSource());
        task.setTriggerType("MANUAL");
        task.setTriggerBy(username);
        crawlMapper.insertTask(task);

        // 必须在事务提交后再入队：提交前入队时，采集进程会先读到「不存在的任务行」
        // 而直接跳过，任务只能等 30s 兜底扫描，表现为触发后长时间 PENDING。
        String taskId = String.valueOf(task.getId());
        afterCommit(() -> {
            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                redis.opsForValue().set("crawl:idem:" + idempotencyKey, taskId, IDEM_TTL);
            }
            try {
                redis.opsForList().leftPush(QUEUE_KEY, taskId);
            } catch (Exception ex) {
                // 队列不可用时依赖 Python 每 30s 扫描 PENDING 兜底
                log.warn("任务入队失败 taskId={} error={}", taskId, ex.getMessage());
            }
        });
        audit(username, "CRAWL_TRIGGER", "task:" + task.getTaskNo(), start);
        return Map.of("taskId", task.getId(), "taskNo", task.getTaskNo());
    }

    /**
     * 事务提交后执行；无活动事务时立即执行。
     */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private CrawlConfigEntity resolveConfig(CreateTaskReq req) {
        if (req.configId() != null) {
            CrawlConfigEntity config = crawlMapper.findConfig(req.configId());
            if (config == null) {
                throw new BizException(ResultCode.NOT_FOUND, "采集配置不存在");
            }
            return config;
        }
        if (req.source() == null || req.source().isBlank()
                || req.keyword() == null || req.keyword().isBlank()) {
            throw new BizException(ResultCode.PARAM_INVALID, "configId 与 source/keyword 至少提供一组");
        }
        CrawlConfigEntity config = new CrawlConfigEntity();
        config.setSource(req.source().trim());
        config.setKeyword(req.keyword().trim());
        config.setCityCode(req.cityCode() == null ? "" : req.cityCode().trim());
        config.setMaxPage(3);
        config.setCronExpr("0 2 * * *");
        config.setEnabled(0);
        crawlMapper.insertConfig(config);
        return config;
    }

    public PageResult<CrawlTaskEntity> list(String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = crawlMapper.countTasks(status);
        List<CrawlTaskEntity> list = total == 0 ? List.of()
                : crawlMapper.listTasks(status, (safePage - 1) * safeSize, safeSize);
        return PageResult.of(total, safePage, safeSize, list);
    }

    public TaskProgressVO progress(Long taskId) {
        CrawlTaskEntity task = crawlMapper.findTask(taskId);
        if (task == null) {
            throw new BizException(ResultCode.NOT_FOUND, "任务不存在");
        }
        Map<Object, Object> hash = Map.of();
        try {
            hash = redis.opsForHash().entries(PROGRESS_KEY + taskId);
        } catch (Exception ex) {
            log.warn("读取任务进度失败，回退数据库 taskId={} error={}", taskId, ex.getMessage());
        }
        String status = hash.isEmpty() ? task.getStatus() : String.valueOf(hash.get("status"));
        int pageDone = hash.isEmpty() ? nvl(task.getPageDone()) : parseInt(hash.get("pageDone"));
        int pageTotal = hash.isEmpty() ? nvl(task.getPageTotal()) : parseInt(hash.get("pageTotal"));
        int saved = hash.isEmpty() ? nvl(task.getSavedCount()) : parseInt(hash.get("savedCount"));
        int fail = hash.isEmpty() ? nvl(task.getFailCount()) : parseInt(hash.get("failCount"));
        long elapsed = hash.isEmpty() ? elapsedFromDb(task) : parseLong(hash.get("elapsedMs"));
        String heartbeat = hash.isEmpty()
                ? (task.getHeartbeatTime() == null ? "" : task.getHeartbeatTime().toString().replace('T', ' '))
                : String.valueOf(hash.get("heartbeat"));
        return new TaskProgressVO(taskId, task.getTaskNo(), status, pageDone, pageTotal,
                saved, fail, elapsed, heartbeat);
    }

    public Map<String, Object> stop(Long taskId, String username) {
        CrawlTaskEntity task = crawlMapper.findTask(taskId);
        if (task == null) {
            throw new BizException(ResultCode.NOT_FOUND, "任务不存在");
        }
        if ("SUCCESS".equals(task.getStatus()) || "FAILED".equals(task.getStatus())
                || "STOPPED".equals(task.getStatus())) {
            return Map.of("status", task.getStatus(), "forced", false);
        }
        redis.opsForValue().set(CANCEL_KEY + taskId, "1", CANCEL_TTL);
        boolean stopped = false;
        for (int i = 0; i < 20; i++) {
            try {
                Thread.sleep(500);
                Object status = redis.opsForHash().get(PROGRESS_KEY + taskId, "status");
                if ("STOPPED".equals(String.valueOf(status))) {
                    stopped = true;
                    break;
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ex) {
                log.warn("轮询任务停止状态失败 taskId={} error={}", taskId, ex.getMessage());
                break;
            }
        }
        if (!stopped) {
            crawlMapper.forceStop(taskId, "STOPPED", "管理端强制停止");
        }
        audit(username, "CRAWL_STOP", "task:" + task.getTaskNo(), System.currentTimeMillis());
        return Map.of("status", "STOPPED", "forced", !stopped);
    }

    public PageResult<CrawlConfigEntity> configs(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = crawlMapper.countConfigs();
        List<CrawlConfigEntity> list = total == 0 ? List.of()
                : crawlMapper.listConfigs((safePage - 1) * safeSize, safeSize);
        return PageResult.of(total, safePage, safeSize, list);
    }

    @Transactional
    public CrawlConfigEntity updateConfig(Long id, UpdateConfigReq req, String username) {
        CrawlConfigEntity config = crawlMapper.findConfig(id);
        if (config == null) {
            throw new BizException(ResultCode.NOT_FOUND, "采集配置不存在");
        }
        if (req.keyword() != null) {
            if (req.keyword().isBlank() || req.keyword().length() > 64) {
                throw new BizException(ResultCode.PARAM_INVALID, "keyword 长度需为 1-64");
            }
            config.setKeyword(req.keyword().trim());
        }
        if (req.cityCode() != null) {
            config.setCityCode(req.cityCode().trim());
        }
        if (req.maxPage() != null) {
            if (req.maxPage() < 1 || req.maxPage() > 50) {
                throw new BizException(ResultCode.PARAM_INVALID, "maxPage 取值范围为 1-50");
            }
            config.setMaxPage(req.maxPage());
        }
        if (req.cronExpr() != null) {
            if (!validCron(req.cronExpr())) {
                throw new BizException(ResultCode.PARAM_INVALID, "cronExpr 非法，需为 5 段表达式");
            }
            config.setCronExpr(req.cronExpr().trim());
        }
        if (req.enabled() != null) {
            config.setEnabled(req.enabled() ? 1 : 0);
        }
        crawlMapper.updateConfig(config);
        audit(username, "CRAWL_CONFIG_UPDATE", "config:" + id, System.currentTimeMillis());
        return config;
    }

    private boolean validCron(String expr) {
        String[] parts = expr.trim().split("\\s+");
        if (parts.length != 5) {
            return false;
        }
        for (String part : parts) {
            if (!CRON_PATTERN.matcher(part).matches()) {
                return false;
            }
        }
        return true;
    }

    private void audit(String operator, String action, String target, long start) {
        try {
            operationLogMapper.insert(MDC.get("traceId"), operator, "internal", action, target,
                    null, "SUCCESS", null, (int) (System.currentTimeMillis() - start));
        } catch (Exception ex) {
            log.warn("审计日志写入失败 action={} error={}", action, ex.getMessage());
        }
    }

    private long elapsedFromDb(CrawlTaskEntity task) {
        if (task.getStartTime() == null) {
            return 0;
        }
        LocalDateTime end = task.getEndTime() == null ? LocalDateTime.now() : task.getEndTime();
        return Duration.between(task.getStartTime(), end).toMillis();
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private int parseInt(Object value) {
        try {
            return value == null ? 0 : Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private long parseLong(Object value) {
        try {
            return value == null ? 0 : Long.parseLong(value.toString());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
