"""枚举与城市归一。

设计依据：系统设计文档 8.5、8.6 与「数据与接口契约」第 9 节固定枚举。
本模块不访问数据库，字典通过构造参数注入，便于单元测试。
"""

from __future__ import annotations

import re
from dataclasses import dataclass

EDUCATION_ENUM = ("不限", "大专", "本科", "硕士", "博士")
EXPERIENCE_ENUM = ("不限", "应届及以下", "1-3年", "3-5年", "5-10年", "10年以上")
COMPANY_SIZE_ENUM = ("<20", "20-99", "100-499", "500-999", "1000-9999", "10000+")
CATEGORY_ENUM = ("算法", "数据", "后端", "前端", "测试", "运维", "产品", "设计", "运营", "其他")

_EDU_RULES: tuple[tuple[re.Pattern[str], str], ...] = (
    (re.compile(r"博士|phd", re.I), "博士"),
    (re.compile(r"硕士|研究生|mba", re.I), "硕士"),
    (re.compile(r"本科|学士|统招"), "本科"),
    (re.compile(r"大专|专科|高职"), "大专"),
    (re.compile(r"不限|无要求|学历不限|不限制"), "不限"),
)

_EXP_RULES: tuple[tuple[re.Pattern[str], str], ...] = (
    (re.compile(r"不限"), "不限"),
    (re.compile(r"应届|在校|实习|无经验|1年以下"), "应届及以下"),
    (re.compile(r"5\s*[-~至]\s*10|五到十年"), "5-10年"),
    (re.compile(r"3\s*[-~至]\s*5|三到五年"), "3-5年"),
    (re.compile(r"10\s*年|十年"), "10年以上"),
    (re.compile(r"1\s*[-~至]\s*3|一至三年|1年以上|2年"), "1-3年"),
)

_SIZE_RULES: tuple[tuple[re.Pattern[str], str], ...] = (
    (re.compile(r"10000|万人|万以上|10000\+"), "10000+"),
    (re.compile(r"1000\s*[-~至]\s*9999|千人|1000人以上"), "1000-9999"),
    (re.compile(r"500\s*[-~至]\s*999|500人以上"), "500-999"),
    (re.compile(r"100\s*[-~至]\s*499|100人以上"), "100-499"),
    (re.compile(r"20\s*[-~至]\s*99|20人以上"), "20-99"),
    (re.compile(r"少于\s*20|20人以下|0\s*[-~至]\s*19"), "<20"),
)

_CATEGORY_RULES: tuple[tuple[re.Pattern[str], str], ...] = (
    (re.compile(r"算法|机器学习|深度学习|NLP|CV|推荐|大模型|数据挖掘", re.I), "算法"),
    (re.compile(r"数据分析|数据开发|数仓|BI|ETL|数据工程", re.I), "数据"),
    (re.compile(r"Java|Golang|\bGo\b|Python|PHP|Node|C\+\+|后端|服务端|架构师", re.I), "后端"),
    (re.compile(r"前端|Web|Vue|React|小程序|H5|UI\s*开发", re.I), "前端"),
    (re.compile(r"测试|QA|测开", re.I), "测试"),
    (re.compile(r"运维|SRE|DevOps|K8s|云计算|DBA", re.I), "运维"),
    (re.compile(r"产品经理|产品设计|需求分析", re.I), "产品"),
    (re.compile(r"UI|UX|视觉|交互设计", re.I), "设计"),
    (re.compile(r"运营|市场|增长|内容", re.I), "运营"),
)

_SUFFIX_RE = re.compile(r"(市|区|县|自治州|地区|盟)$")


def education(text: str | None) -> str | None:
    """学历文本 -> 固定枚举；无法识别返回 None（不伪造「不限」）。"""
    if not text:
        return None
    for pattern, value in _EDU_RULES:
        if pattern.search(text):
            return value
    return None


def experience(text: str | None) -> str | None:
    """经验文本 -> 固定枚举；先匹配长区间，避免「5-10年」被「1年」截获。"""
    if not text:
        return None
    for pattern, value in _EXP_RULES:
        if pattern.search(text):
            return value
    return None


def company_size(text: str | None) -> str | None:
    if not text:
        return None
    for pattern, value in _SIZE_RULES:
        if pattern.search(text):
            return value
    return None


def category(title: str | None) -> str:
    """标题关键词分类，顺序即优先级。未命中归「其他」。"""
    if not title:
        return "其他"
    for pattern, value in _CATEGORY_RULES:
        if pattern.search(title):
            return value
    return "其他"


@dataclass(frozen=True)
class CityHit:
    city_code: str | None
    district: str | None
    matched: bool


class CityIndex:
    """城市三级匹配索引。输入为 city_dict 行集合。"""

    def __init__(self, rows: list[dict]) -> None:
        self._by_short: dict[str, str] = {}
        self._by_name: dict[str, str] = {}
        self._districts: dict[str, tuple[str, str]] = {}
        for row in rows:
            code = row["code"]
            name = row.get("name") or ""
            short = row.get("short_name") or ""
            level = int(row.get("level") or 0)
            if level == 3:
                parent = row.get("parent_code")
                if parent:
                    # 保留区县全称入库，短名仅用于展示
                    self._districts[name] = (parent, name)
            elif level == 2:
                if short:
                    self._by_short[short] = code
                if name:
                    self._by_name[name] = code

    def match(self, text: str | None) -> CityHit:
        if not text:
            return CityHit(None, None, False)
        t = text.strip()
        district = next((name for name in self._districts if name in t), None)

        # 1 精确短名匹配（避免「上海路」命中上海）
        if t in self._by_short:
            return CityHit(self._by_short[t], district, True)

        # 2 全称包含匹配（「浙江省杭州市」-> 杭州市）
        for name, code in sorted(self._by_name.items(), key=lambda kv: len(kv[0]), reverse=True):
            if name in t:
                return CityHit(code, district, True)

        # 3 区县反查（「朝阳区」-> 110100）
        if district:
            parent, short = self._districts[district]
            return CityHit(parent, short, True)

        # 4 后缀剥离后重试全称匹配（「杭州」已是短名，不重复匹配短名，避免「上海路」误判）
        stripped = _SUFFIX_RE.sub("", t)
        if stripped != t:
            for name, code in self._by_name.items():
                if name in stripped:
                    return CityHit(code, district, True)

        return CityHit(None, None, False)
