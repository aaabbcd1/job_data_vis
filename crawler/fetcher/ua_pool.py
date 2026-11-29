"""UA 轮换：同一站点固定 UA，避免会话内频繁变化触发风控。"""

from __future__ import annotations

import random

_DEFAULT_UAS = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36",
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36",
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36",
)


class UaPool:
    def __init__(self, uas: tuple[str, ...] = _DEFAULT_UAS) -> None:
        self._uas = uas
        self._by_source: dict[str, str] = {}

    def pick(self, source: str) -> str:
        if source not in self._by_source:
            self._by_source[source] = random.choice(self._uas)
        return self._by_source[source]
