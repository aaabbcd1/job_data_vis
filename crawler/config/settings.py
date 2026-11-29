"""环境变量与默认配置。

所有可调参数集中在此，禁止在业务模块散落魔法值。
"""

from __future__ import annotations

import os
from dataclasses import dataclass, field
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent


def _int(name: str, default: int) -> int:
    try:
        return int(os.getenv(name, str(default)))
    except ValueError:
        return default


def _float(name: str, default: float) -> float:
    try:
        return float(os.getenv(name, str(default)))
    except ValueError:
        return default


@dataclass(frozen=True)
class Settings:
    # MySQL
    mysql_host: str = os.getenv("MYSQL_HOST", "127.0.0.1")
    mysql_port: int = _int("MYSQL_PORT", 3306)
    mysql_user: str = os.getenv("MYSQL_USER", "jobinsight")
    mysql_password: str = os.getenv("MYSQL_PASSWORD", "jobinsight")
    mysql_db: str = os.getenv("MYSQL_DATABASE", "jobinsight")
    # Redis
    redis_url: str = os.getenv("REDIS_URL", "redis://127.0.0.1:6379/0")
    queue_key: str = os.getenv("CRAWL_QUEUE_KEY", "crawl:queue")
    # 限速
    rate_min_interval: float = _float("CRAWL_MIN_INTERVAL", 1.5)
    rate_max_interval: float = _float("CRAWL_MAX_INTERVAL", 3.5)
    # 网络
    connect_timeout: float = _float("CRAWL_CONNECT_TIMEOUT", 5.0)
    read_timeout: float = _float("CRAWL_READ_TIMEOUT", 15.0)
    retry_times: int = _int("CRAWL_RETRY_TIMES", 3)
    # 任务
    max_pages: int = _int("CRAWL_MAX_PAGES", 5)
    heartbeat_seconds: int = _int("CRAWL_HEARTBEAT_SECONDS", 30)
    task_timeout_seconds: int = _int("CRAWL_TASK_TIMEOUT_SECONDS", 5400)
    pending_scan_seconds: int = _int("CRAWL_PENDING_SCAN_SECONDS", 30)
    fail_rate_threshold: float = _float("CRAWL_FAIL_RATE_THRESHOLD", 0.2)
    raw_keep_days: int = _int("CRAWL_RAW_KEEP_DAYS", 7)
    # 路径
    sources_yaml: Path = field(default_factory=lambda: BASE_DIR / "config" / "sources.yaml")
    log_level: str = os.getenv("LOG_LEVEL", "INFO")

    @property
    def mysql_kwargs(self) -> dict:
        return {
            "host": self.mysql_host,
            "port": self.mysql_port,
            "user": self.mysql_user,
            "password": self.mysql_password,
            "database": self.mysql_db,
            "charset": "utf8mb4",
        }


settings = Settings()
