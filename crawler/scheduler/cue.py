"""5 段 cron 解析与下次触发时间计算。

字段顺序：分 时 日 月 周；周字段 0=周日。只支持 *、*/n、a-b、a,b 与数字，
与 crawl_config.cron_expr 的约定一致（系统设计文档 6.2）。
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, timedelta

_LIMITS = ((0, 59), (0, 23), (1, 31), (1, 12), (0, 6))


class CronError(ValueError):
    """cron 表达式非法。"""


def _parse_field(expr: str, low: int, high: int) -> set[int]:
    values: set[int] = set()
    for part in expr.split(","):
        part = part.strip()
        if not part:
            raise CronError("空字段")
        if part == "*":
            values.update(range(low, high + 1))
            continue
        if part.startswith("*/"):
            step = int(part[2:])
            if step <= 0:
                raise CronError("步长必须为正")
            values.update(range(low, high + 1, step))
            continue
        if "-" in part:
            a, b = part.split("-", 1)
            start, end = int(a), int(b)
            if start > end:
                raise CronError("区间起点大于终点")
            values.update(range(start, end + 1))
            continue
        value = int(part)
        if not low <= value <= high:
            raise CronError(f"取值越界: {value}")
        values.add(value)
    return values


@dataclass(frozen=True)
class CronSpec:
    minutes: frozenset[int]
    hours: frozenset[int]
    days: frozenset[int]
    months: frozenset[int]
    weekdays: frozenset[int]
    dom_any: bool
    dow_any: bool

    @classmethod
    def parse(cls, expr: str) -> "CronSpec":
        parts = expr.split()
        if len(parts) != 5:
            raise CronError("cron 必须为 5 段：分 时 日 月 周")
        parsed = [_parse_field(p, low, high) for p, (low, high) in zip(parts, _LIMITS)]
        return cls(
            minutes=frozenset(parsed[0]),
            hours=frozenset(parsed[1]),
            days=frozenset(parsed[2]),
            months=frozenset(parsed[3]),
            weekdays=frozenset(parsed[4]),
            dom_any=parts[2].strip() == "*",
            dow_any=parts[4].strip() == "*",
        )

    def matches(self, dt: datetime) -> bool:
        if dt.minute not in self.minutes or dt.hour not in self.hours:
            return False
        if dt.month not in self.months:
            return False
        cron_dow = (dt.weekday() + 1) % 7
        day_ok = dt.day in self.days
        week_ok = cron_dow in self.weekdays
        if self.dom_any and self.dow_any:
            return True
        if self.dom_any:
            return week_ok
        if self.dow_any:
            return day_ok
        return day_ok or week_ok


def next_run(expr: str, base: datetime) -> datetime:
    """返回 base 之后（不含 base）最近一次触发时间。"""
    spec = CronSpec.parse(expr)
    candidate = (base + timedelta(minutes=1)).replace(second=0, microsecond=0)
    for _ in range(366 * 24 * 60):
        if spec.matches(candidate):
            return candidate
        candidate += timedelta(minutes=1)
    raise CronError("一年内无触发时间，请检查表达式")
