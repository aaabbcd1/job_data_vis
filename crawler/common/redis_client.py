"""Redis 连接。

采集层只允许写：任务队列、进度、取消标志、游标；不得写 stats:*。
"""

from __future__ import annotations

import redis

from crawler.config.settings import settings


def create_redis() -> redis.Redis:
    return redis.Redis.from_url(settings.redis_url, decode_responses=True)
