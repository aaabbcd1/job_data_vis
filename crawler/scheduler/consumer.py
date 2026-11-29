"""队列消费 + PENDING 兜底扫描 + cron 增量触发。

单抓取线程串行执行，符合「单站点 QPS ≤ 1」的合规约束。
"""

from __future__ import annotations

import logging
import time
from datetime import date, datetime

import redis



from crawler.config.settings import Settings, settings as default_settings
from crawler.repository.job_repo import JobRepository
from crawler.repository.task_repo import TaskRepository
from crawler.scheduler import cue
from crawler.scheduler.task_runner import TaskRunner

log = logging.getLogger(__name__)


class TaskConsumer:
    def __init__(
        self,
        redis,
        conn,
        runner: TaskRunner,
        settings: Settings = default_settings,
    ) -> None:
        self._redis = redis
        self._conn = conn
        self._runner = runner
        self._tasks = TaskRepository(conn)
        self._jobs = JobRepository(conn)
        self._settings = settings
        self._next_runs: dict[int, datetime] = {}
        self._last_cleanup: date | None = None

    def _init_cron(self) -> None:
        now = datetime.now()
        for config in self._tasks.enabled_configs():
            try:
                self._next_runs[int(config["id"])] = cue.next_run(config["cron_expr"], now)
            except cue.CronError as exc:
                log.error("配置 %s 的 cron 非法: %s", config["id"], exc)

    def _fire_due_cron(self) -> None:
        now = datetime.now()
        for config in self._tasks.enabled_configs():
            config_id = int(config["id"])
            next_at = self._next_runs.get(config_id)
            if next_at is None:
                continue
            if now < next_at:
                continue
            try:
                self._next_runs[config_id] = cue.next_run(config["cron_expr"], now)
            except cue.CronError:
                self._next_runs.pop(config_id, None)
                continue
            if self._tasks.has_active_task(config_id):
                log.info("配置 %s 已有进行中的任务，跳过本次 cron 触发", config_id)
                continue
            task_no = self._tasks.new_task_no()
            task_id = self._tasks.create_task(config, task_no, "CRON")
            self._redis.lpush(self._settings.queue_key, task_id)
            log.info("cron 触发任务 taskNo=%s configId=%s", task_no, config_id)

    def _scan_pending(self) -> None:
        for task_id in self._tasks.pending_ids():
            if self._redis.lpos(self._settings.queue_key, task_id) is not None:
                continue
            log.info("兜底扫描到 PENDING 任务 taskId=%s", task_id)
            self._run(task_id)

    def _run(self, task_id: int) -> None:
        try:
            self._runner.run(task_id)
        except Exception as exc:  # 单任务异常不能拖垮调度线程
            log.exception("任务 %s 执行异常: %s", task_id, exc)
            try:
                self._tasks.finish(task_id, "FAILED", 0, 0, 0, 0, f"任务异常: {exc}")
            except Exception:
                log.exception("任务 %s 状态回写失败", task_id)

    def _maybe_cleanup_raw(self) -> None:
        now = datetime.now()
        if now.hour != 4 or self._last_cleanup == now.date():
            return
        try:
            removed = self._jobs.cleanup_raw(self._settings.raw_keep_days)
            self._last_cleanup = now.date()
            log.info("原始层清理完成 removed=%s", removed)
        except Exception as exc:
            log.exception("原始层清理失败: %s", exc)

    def run_forever(self) -> None:
        last_scan = 0.0
        last_zombie = 0.0
        cron_ready = False
        log.info("采集消费者启动，队列=%s", self._settings.queue_key)
        while True:
            if not cron_ready:
                try:
                    self._init_cron()
                    cron_ready = True
                except Exception as exc:  # 数据库暂不可用时不退出，稍后重试
                    log.warning("cron 初始化失败，5s 后重试: %s", exc)
                    time.sleep(5)
                    continue
            try:
                self._fire_due_cron()
                item = self._redis.brpop(self._settings.queue_key, timeout=5)
                if item:
                    self._run(int(item[1]))

                now = time.monotonic()
                if now - last_scan >= self._settings.pending_scan_seconds:
                    self._scan_pending()
                    last_scan = now
                if now - last_zombie >= 60:
                    self._tasks.fail_zombies(10)
                    self._maybe_cleanup_raw()
                    last_zombie = now
            except redis.RedisError as exc:
                # Redis 重启或网络抖动时消费者必须存活，否则任务队列会停摆
                log.warning("Redis 不可用，5s 后重试: %s", exc)
                time.sleep(5)
            except Exception as exc:  # 单轮异常不退出循环
                log.exception("消费循环异常，2s 后继续: %s", exc)
                time.sleep(2)
