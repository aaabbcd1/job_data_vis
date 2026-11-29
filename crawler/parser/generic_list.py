"""通用列表页解析器。

选择器集中在本文件常量区，不在逻辑中散落。真实站点接入时新增 BaseParser 子类，
不要修改本解析器的字段规则。
"""

from __future__ import annotations

import html as html_lib
import re

from crawler.parser.base import BaseParser, ParseError, RawJob
from crawler.parser.registry import register

_ARTICLE_RE = re.compile(
    r'<article[^>]*data-source-id="([^"]+)"[^>]*>(.*?)</article>', re.S
)
_URL_RE = re.compile(r'data-url="([^"]*)"')


def _field(block: str, cls: str) -> str:
    m = re.search(
        rf'<([a-zA-Z][a-zA-Z0-9]*)[^>]*class="{cls}"[^>]*>(.*?)</\1>', block, re.S
    )
    if not m:
        return ""
    text = re.sub(r"<[^>]+>", " ", m.group(2))
    return re.sub(r"\s+", " ", html_lib.unescape(text)).strip()


@register
class GenericListParser(BaseParser):
    source = "generic_list"

    def parse_list(self, html: str) -> list[RawJob]:
        if not html or "data-source-id" not in html:
            raise ParseError("列表页无职位卡片，疑似页面结构变更或被拦截")
        jobs: list[RawJob] = []
        for source_id, block in _ARTICLE_RE.findall(html):
            title = _field(block, "job-title")
            if not title:
                continue
            url_match = _URL_RE.search(block)
            jobs.append(
                RawJob(
                    source=self.source,
                    source_id=source_id.strip(),
                    title=title,
                    company=_field(block, "company"),
                    city_text=_field(block, "city"),
                    salary_text=_field(block, "salary"),
                    edu_text=_field(block, "edu"),
                    exp_text=_field(block, "exp"),
                    company_size_text=_field(block, "size"),
                    industry=_field(block, "industry"),
                    desc=_field(block, "desc"),
                    url=url_match.group(1) if url_match else "",
                    publish_date_text=_field(block, "publish"),
                )
            )
        if not jobs:
            raise ParseError("职位卡片解析结果为空")
        return jobs
