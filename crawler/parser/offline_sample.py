"""离线样本解析器：断网演示与集成测试的兜底数据源。

读取固定 HTML 快照，按页面标记重写 source_id，保证：
1. job_raw 保存的是可重放的 HTML 快照（满足 FR-06）；
2. 多页抓取不产生重复行。
"""

from __future__ import annotations

import re
from pathlib import Path

from crawler.parser.base import BaseParser, RawJob
from crawler.parser.generic_list import GenericListParser
from crawler.parser.registry import register

FIXTURE = Path(__file__).resolve().parent.parent / "fixtures" / "sample_list.html"
_PAGE_RE = re.compile(r"<!--page:(\d+)-->")


@register
class OfflineSampleParser(BaseParser):
    source = "offline_sample"

    def __init__(self) -> None:
        self._delegate = GenericListParser()

    def parse_list(self, html: str) -> list[RawJob]:
        content = html or FIXTURE.read_text(encoding="utf-8")
        m = _PAGE_RE.search(content)
        page = int(m.group(1)) if m else 1
        jobs = self._delegate.parse_list(content)
        for job in jobs:
            job.source = self.source
            job.source_id = f"off-{page}-{job.source_id}"
        return jobs
