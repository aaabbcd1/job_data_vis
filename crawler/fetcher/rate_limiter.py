"""站点级最小间隔限速。

设计依据：系统设计文档 3.4。两次请求开始时间差 ≥ min_interval，
并在 [min, max] 区间内随机抖动，实际 QPS 约 0.3-0.6。
"""

from __future__ import annotations

import random
import threading
import time


class RateLimiter:
    def __init__(self, min_interval: float = 1.5, max_interval: float = 3.5) -> None:
        self.min_interval = min_interval
        self.max_interval = max_interval
        self._last: dict[str, float] = {}
        self._lock = threading.Lock()

    def acquire(self, source: str) -> None:
        # 在锁内只做「预约时间片」，睡眠放到锁外，避免多源并发时互相阻塞
        with self._lock:
            now = time.monotonic()
            slot = max(now, self._last.get(source, now))
            interval = random.uniform(self.min_interval, self.max_interval)
            self._last[source] = slot + interval
        wait = slot - time.monotonic()
        if wait > 0:
            time.sleep(wait)
