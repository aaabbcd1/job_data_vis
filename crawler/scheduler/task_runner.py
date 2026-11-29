"""单任务执行器。

每页流程：检查取消 -> 抓取 -> 原始层落库 -> 解析 -> 清洗 -> 幂等入库 -> 回写进度。
单页失败不中断任务，失败率 > 20% 才判定 FAILED。
"""

from __future__ import annotations

import logging
import time

from crawler.cleaner.normalizer import CityIndex
from crawler.cleaner.pipeline import CleanPipeline
from crawler.cleaner.skill_matcher import SkillMatcher
from crawler.common.metrics import TaskMetrics
from crawler.config.settings import Settings, settings as default_settings
from crawler.fetcher.http_client import HttpFetcher
from crawler.parser import registry
from crawler.parser.base import ParseError
from crawler.parser.offline_sample import FIXTURE
from crawler.repository.dict_repo import DictRepository
from crawler.repository.job_repo import JobRepository
from crawler.repository.task_repo import TaskRepository

log = logging.getLogger(__name__)

PROGRESS_KEY = "crawl:task:{}"
CANCEL_KEY = "crawl:cancel:{}"
PROGRESS_TTL = 7200


class TaskRunner:
    def __init__(
        self,
        redis,
        fetcher: HttpFetcher,
        task_repo: TaskRepository,
        job_repo: JobRepository,
        dict_repo: DictRepository,
        settings: Settings = default_settings,
    ) -> None:
        self._redis = redis
        self._fetcher = fetcher
        self._tasks = task_repo
        self._jobs = job_repo
        self._dicts = dict_repo
        self._settings = settings
        self._pipeline: CleanPipeline | None = None

    def _ensure_pipeline(self) -> CleanPipeline:
        if self._pipeline is None:
            city_index = CityIndex(self._dicts.load_cities())
            matcher = SkillMatcher(self._dicts.load_skills())
            self._pipeline = CleanPipeline(city_index, matcher)
        return self._pipeline

    def _cancelled(self, task_id: int) -> bool:
        return bool(self._redis.exists(CANCEL_KEY.format(task_id)))

    def _progress(self, task: dict, metrics: TaskMetrics, status: str) -> None:
        key = PROGRESS_KEY.format(task["id"])
        self._redis.hset(
            key,
            mapping={
                "status": status,
                "pageDone": metrics.page_done,
                "pageTotal": metrics.page_total,
                "savedCount": metrics.saved,
                "failCount": metrics.failed,
                "heartbeat": time.strftime("%Y-%m-%d %H:%M:%S"),
                "elapsedMs": metrics.elapsed_ms,
            },
        )
        self._redis.expire(key, PROGRESS_TTL)

    def run(self, task_id: int) -> None:
        task = self._tasks.get(task_id)
        if not task or task["status"] not in ("PENDING", "RUNNING"):
            return
        source = task["source"]
        max_page = int(task.get("cfg_max_page") or self._settings.max_pages)
        keyword = task.get("cfg_keyword") or "全量"
        city_code = task.get("cfg_city")

        self._tasks.mark_running(task_id, max_page)
        metrics = TaskMetrics(page_total=max_page)
        log.info("[%s] 任务开始 source=%s keyword=%s", task["task_no"], source, keyword)
        self._progress(task, metrics, "RUNNING")

        try:
            parser = registry.get(source)
            pipeline = self._ensure_pipeline()
        except KeyError as exc:
            self._tasks.finish(task_id, "FAILED", 0, 0, 0, 0, str(exc))
            log.error("[%s] 任务初始化失败: %s", task["task_no"], exc)
            return

        cursor = self._tasks.load_cursor(task_id)
        start_page = int(cursor["page_no"]) + 1 if cursor else 1
        last_heartbeat = time.monotonic()

        for page in range(start_page, max_page + 1):
            if self._cancelled(task_id):
                self._finish(task, metrics, "STOPPED", "收到取消信号")
                return
            if metrics.elapsed_ms / 1000 > self._settings.task_timeout_seconds:
                self._finish(task, metrics, "FAILED", "任务执行超时")
                return

            html, fetch_failed = self._load_page(source, page, keyword, city_code)
            if fetch_failed:
                metrics.failed += 1
                metrics.page_done = page
                self._progress(task, metrics, "RUNNING")
                last_heartbeat = self._tick_heartbeat(task_id, last_heartbeat)
                continue

            raw_id = self._jobs.insert_raw(task_id, source, page, keyword, city_code, html)
            try:
                raw_jobs = parser.parse_list(html)
            except ParseError as exc:
                metrics.failed += 1
                self._jobs.mark_raw(raw_id, "FAIL", str(exc))
                self._progress(task, metrics, "RUNNING")
                log.warning("[%s] 第 %s 页解析失败: %s", task["task_no"], page, exc)
                last_heartbeat = self._tick_heartbeat(task_id, last_heartbeat)
                continue

            page_saved = 0
            for raw in raw_jobs:
                metrics.fetched += 1
                record, issues = pipeline.run(raw)
                for issue in issues:
                    metrics.add_issue(issue.code)
                if record is None:
                    metrics.failed += 1
                    continue
                result = self._jobs.upsert(record)
                if result.job_id is None:
                    metrics.failed += 1
                elif result.duplicate or not result.inserted:
                    # 指纹重复或本次仅为更新，都不算今日新增
                    metrics.duplicated += 1
                else:
                    metrics.saved += 1
                    page_saved += 1

            self._jobs.mark_raw(raw_id, "SUCCESS")
            metrics.page_done = page
            self._tasks.save_cursor(task_id, 0, keyword, page)
            self._progress(task, metrics, "RUNNING")
            log.info(
                "[%s] page=%s/%s saved=%s fail=%s cost=%sms",
                task["task_no"], page, max_page, page_saved, metrics.failed, metrics.elapsed_ms,
            )

            last_heartbeat = self._tick_heartbeat(task_id, last_heartbeat)

        # 一页都没抓到说明全部失败，判定 FAILED 而不是「0 条成功」
        if metrics.fetched == 0:
            self._finish(task, metrics, "FAILED", "全部页面抓取失败，无有效职位")
            return
        rate = metrics.failed / metrics.fetched
        if rate > self._settings.fail_rate_threshold:
            self._finish(task, metrics, "FAILED", f"失败率过高: {rate:.0%}")
        else:
            self._finish(task, metrics, "SUCCESS", None)

    def _tick_heartbeat(self, task_id: int, last: float) -> float:
        """按时间间隔写心跳，保证任何分支（成功/失败/取消前）都能刷新活性。"""
        now = time.monotonic()
        if now - last >= self._settings.heartbeat_seconds:
            self._tasks.heartbeat(task_id)
            return now
        return last

    def _load_page(self, source: str, page: int, keyword: str, city_code: str | None) -> tuple[str, bool]:
        """离线源读取固定快照，在线源走 HttpFetcher。返回 (html, 是否失败)。"""
        if source == "offline_sample":
            return FIXTURE.read_text(encoding="utf-8") + f"<!--page:{page}-->", False
        config = self._source_config(source)
        url = (
            f"{config.get('base_url', '')}{config.get('list_path', '')}"
            f"?keyword={keyword}&city={city_code or ''}&page={page}"
        )
        result = self._fetcher.fetch(url, source)
        return (result.html, False) if result.ok else ("", True)

    def _source_config(self, source: str) -> dict:
        import yaml  # 仅在线源需要，避免离线演示时强依赖

        data = yaml.safe_load(self._settings.sources_yaml.read_text(encoding="utf-8"))
        return (data.get("sources") or {}).get(source, {})

    def _finish(self, task: dict, metrics: TaskMetrics, status: str, error: str | None) -> None:
        self._tasks.finish(
            task["id"], status, metrics.page_done, metrics.fetched,
            metrics.saved, metrics.failed, error,
        )
        self._progress(task, metrics, status)
        log.info(
            "[%s] 任务结束 status=%s fetched=%s saved=%s dup=%s fail=%s cost=%sms",
            task["task_no"], status, metrics.fetched, metrics.saved,
            metrics.duplicated, metrics.failed, metrics.elapsed_ms,
        )
