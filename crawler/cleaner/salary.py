"""薪资文本解析。

设计依据：系统设计文档 8.1。所有薪资统一折算为「元/月」整数。
解析失败区分两类：面议（unknown）与异常（invalid），后者不参与薪资统计并产生 issue。
"""

from __future__ import annotations

import re
from dataclasses import dataclass, field

# 单位系数
UNIT: dict[str, int] = {"千": 1000, "k": 1000, "万": 10000, "w": 10000, "元": 1, "": 1}
# 周期折算为「月」的系数：年 -> 1/12，天 -> 22 个工作日，时 -> 22 × 8
PERIOD: dict[str, float] = {
    "月": 1.0,
    "年": 1 / 12,
    "天": 22.0,
    "日": 22.0,
    "时": 176.0,
    "小时": 176.0,
}
MAX_SALARY = 200_000
MIN_SALARY = 1_000

NEGOTIABLE_RE = re.compile(r"面议|薪资面谈|薪资详谈|待遇面谈|negotiable", re.I)
MONTHS_RE = re.compile(r"(\d{1,2})\s*薪")

_NUM = r"\d+(?:\.\d+)?"
_UNIT = r"千|万|k|w|元"
_SEP = r"[-~至—–]"

P_RANGE = re.compile(
    rf"(?P<a>{_NUM})\s*(?P<au>{_UNIT})?\s*{_SEP}\s*(?P<b>{_NUM})\s*(?P<bu>{_UNIT})?"
)
P_ABOVE = re.compile(rf"(?P<a>{_NUM})\s*(?P<au>{_UNIT})\s*(?:以上|起|\+)")
P_BELOW = re.compile(rf"(?P<b>{_NUM})\s*(?P<bu>{_UNIT})\s*(?:以下|以内)")
P_SINGLE = re.compile(rf"(?P<a>{_NUM})\s*(?P<au>{_UNIT})?\s*(?:/|每)\s*(?P<p>天|日|小时|时|月|年)")
PERIOD_RE = re.compile(r"(?:/|每)\s*(天|日|小时|时|月|年)")
# 文本里出现这些词时，允许较低的月薪（实习/兼职/日结）
PART_TIME_RE = re.compile(r"实习|兼职|日结|小时工|计件")


@dataclass(frozen=True)
class SalaryResult:
    """薪资解析结果。unknown=True 表示面议或无有效薪资。"""

    min: int | None = None
    max: int | None = None
    median: int | None = None
    months: int = 12
    unknown: bool = False
    issue: str | None = None
    tags: tuple[str, ...] = field(default_factory=tuple)

    @classmethod
    def unknown_result(cls, reason: str, months: int = 12) -> "SalaryResult":
        return cls(months=months, unknown=True, issue=reason)

    @classmethod
    def invalid(cls, reason: str, months: int = 12) -> "SalaryResult":
        return cls(months=months, unknown=True, issue=reason)


def normalize_text(text: str) -> str:
    """全角转半角、统一小写、压缩空白。仅处理影响解析的字符。"""
    if not text:
        return ""
    out: list[str] = []
    for ch in text:
        code = ord(ch)
        if code == 0x3000:
            out.append(" ")
        elif 0xFF01 <= code <= 0xFF5E:
            out.append(chr(code - 0xFEE0))
        else:
            out.append(ch)
    s = "".join(out).replace("～", "~").replace("－", "-").replace("—", "-")
    s = re.sub(r"\s+", "", s)
    return s.replace("K", "k").replace("W", "w")


def _unit(raw: str | None, fallback: str = "") -> int:
    key = (raw or fallback or "").lower()
    return UNIT.get(key, 1)


def _parse_months(text: str) -> int:
    m = MONTHS_RE.search(text)
    if not m:
        return 12
    months = int(m.group(1))
    return months if 12 <= months <= 24 else 12


def _build(low: float, high: float, months: int, unbounded_low: bool) -> SalaryResult:
    low_i, high_i = round(low), round(high)
    if low_i > high_i:
        return SalaryResult.invalid("MIN_GT_MAX", months)
    if high_i > MAX_SALARY:
        return SalaryResult.invalid("OVER_LIMIT", months)
    if not unbounded_low and low_i < MIN_SALARY:
        return SalaryResult.invalid("TOO_LOW", months)
    return SalaryResult(
        min=low_i,
        max=high_i,
        median=(low_i + high_i) // 2,
        months=months,
        unknown=False,
    )


def parse_salary(text: str, job_type: str = "全职") -> SalaryResult:
    """解析薪资文本，返回元/月的区间与中位数。"""
    if not text or not text.strip():
        return SalaryResult.unknown_result("EMPTY")
    months = _parse_months(normalize_text(text))
    if NEGOTIABLE_RE.search(text):
        return SalaryResult.unknown_result("NEGOTIABLE", months)

    s = normalize_text(text)
    period_key = (PERIOD_RE.search(s).group(1) if PERIOD_RE.search(s) else "月")
    period = PERIOD.get(period_key, 1.0)
    part_time = job_type != "全职" or bool(PART_TIME_RE.search(text))

    # 区间优先。注意「20-30万/年」的单位只写在第二个数上，第一个数继承第二个数的单位。
    m = P_RANGE.search(s)
    if m:
        ua = m.group("au")
        ub = m.group("bu")
        unit_a = _unit(ua, ub or "")
        unit_b = _unit(ub, ua or "")
        low = float(m.group("a")) * unit_a * period
        high = float(m.group("b")) * unit_b * period
        result = _build(low, high, months, unbounded_low=False)
        if result.unknown:
            return result
        return SalaryResult(
            min=result.min,
            max=result.max,
            median=result.median,
            months=months,
            tags=("兼职",) if part_time else (),
        )

    m = P_ABOVE.search(s)
    if m:
        unit = _unit(m.group("au"))
        low = float(m.group("a")) * unit * period
        return _build(low, low * 1.5, months, unbounded_low=False)

    m = P_BELOW.search(s)
    if m:
        unit = _unit(m.group("bu"))
        high = float(m.group("b")) * unit * period
        return _build(0.0, high, months, unbounded_low=True)

    m = P_SINGLE.search(s)
    if m:
        unit = _unit(m.group("au"))
        per = PERIOD.get(m.group("p"), 1.0)
        value = float(m.group("a")) * unit * per
        result = _build(value, value, months, unbounded_low=part_time)
        if result.unknown:
            return result
        return SalaryResult(
            min=result.min,
            max=result.max,
            median=result.median,
            months=months,
            tags=("兼职",) if part_time else (),
        )

    return SalaryResult.unknown_result("UNPARSED", months)
