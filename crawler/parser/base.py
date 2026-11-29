"""解析器契约与原始数据结构。

RawJob 全部为源站原始文本，不做任何单位换算与枚举映射；
解析器不得 import repository，也不得写库。
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass, field


@dataclass
class RawJob:
    """列表页一条职位的原始文本。"""

    source: str
    source_id: str
    title: str = ""
    company: str = ""
    city_text: str = ""
    district_text: str = ""
    salary_text: str = ""
    edu_text: str = ""
    exp_text: str = ""
    company_size_text: str = ""
    industry: str = ""
    desc: str = ""
    url: str = ""
    publish_date_text: str = ""
    extra: dict[str, str] = field(default_factory=dict)


class ParseError(Exception):
    """解析失败（页面结构变化、必需区块缺失）。"""


class BaseParser(ABC):
    """解析器基类。实现类需通过 registry.register 注册到对应 source。"""

    source: str = ""

    @abstractmethod
    def parse_list(self, html: str) -> list[RawJob]:
        """解析列表页，返回原始职位列表。"""
        raise NotImplementedError

    def parse_detail(self, html: str) -> dict[str, str]:
        """解析详情页，返回字段字典。V1.0 默认不实现。"""
        return {}
