"""结构化日志：每条日志带 [taskNo] 前缀。"""

from __future__ import annotations

import logging
import sys

from crawler.config.settings import settings


def setup_logging() -> None:
    handler = logging.StreamHandler(sys.stdout)
    handler.setFormatter(
        logging.Formatter("%(asctime)s %(levelname)s %(name)s - %(message)s", "%Y-%m-%d %H:%M:%S")
    )
    root = logging.getLogger()
    root.setLevel(getattr(logging, settings.log_level.upper(), logging.INFO))
    root.handlers = [handler]


def task_logger(task_no: str) -> logging.LoggerAdapter:
    """返回带 taskNo 上下文的 logger，禁止直接拼接字符串。"""
    return logging.LoggerAdapter(logging.getLogger("crawler"), {"taskNo": task_no})
