"""单任务计数与耗时统计。"""

from __future__ import annotations

import time
from dataclasses import dataclass, field


@dataclass
class TaskMetrics:
    fetched: int = 0
    saved: int = 0
    duplicated: int = 0
    failed: int = 0
    page_done: int = 0
    page_total: int = 0
    started_at: float = field(default_factory=time.monotonic)
    issues: dict[str, int] = field(default_factory=dict)

    @property
    def elapsed_ms(self) -> int:
        return int((time.monotonic() - self.started_at) * 1000)

    def add_issue(self, code: str) -> None:
        self.issues[code] = self.issues.get(code, 0) + 1
