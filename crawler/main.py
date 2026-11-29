"""采集服务入口：初始化 -> 校验字典 -> 启动消费者。

运行：python -m crawler.main
"""

from __future__ import annotations

import logging
import sys

from crawler.common.logger import setup_logging
from crawler.common.redis_client import create_redis
from crawler.config.settings import settings
from crawler.fetcher.http_client import HttpFetcher
from crawler.repository.db import connect
from crawler.repository.dict_repo import DictRepository
from crawler.repository.job_repo import JobRepository
from crawler.repository.task_repo import TaskRepository
from crawler.scheduler.consumer import TaskConsumer
from crawler.scheduler.task_runner import TaskRunner

log = logging.getLogger(__name__)


def main() -> int:
    setup_logging()
    try:
        redis = create_redis()
        redis.ping()
    except Exception as exc:
        log.error("Redis 连接失败: %s", exc)
        return 1

    try:
        conn = connect()
        dict_repo = DictRepository(conn)
        cities = dict_repo.load_cities()
        skills = dict_repo.load_skills()
    except Exception as exc:
        log.error("MySQL 连接或字典加载失败: %s", exc)
        return 1

    log.info("字典加载完成 cities=%s skills=%s", len(cities), len(skills))
    if not cities or not skills:
        log.warning("城市或技能字典为空，清洗结果将大量置空，请先执行 02-dict.sql")

    runner = TaskRunner(
        redis=redis,
        fetcher=HttpFetcher(settings=settings),
        task_repo=TaskRepository(conn),
        job_repo=JobRepository(conn),
        dict_repo=dict_repo,
        settings=settings,
    )
    consumer = TaskConsumer(redis=redis, conn=conn, runner=runner, settings=settings)
    try:
        consumer.run_forever()
    except KeyboardInterrupt:
        log.info("收到退出信号，采集服务停止")
    finally:
        conn.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
