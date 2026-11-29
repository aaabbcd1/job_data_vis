"""内容指纹。

设计依据：系统设计文档 8.3。指纹不含 description / publish_date / source_id，
目的是识别跨源站的同一职位，并保证每日重跑不产生新指纹。
"""

from __future__ import annotations

import hashlib
import re

_SPACE_RE = re.compile(r"\s+")


def _norm(value: str | None) -> str:
    if not value:
        return ""
    return _SPACE_RE.sub(" ", value).strip().lower()


def content_hash(
    title: str,
    company_name: str,
    city_code: str | None,
    salary_min: int | None,
    salary_max: int | None,
    experience: str | None,
) -> str:
    raw = "|".join(
        (
            _norm(title),
            _norm(company_name),
            city_code or "",
            f"{'' if salary_min is None else salary_min}-{'' if salary_max is None else salary_max}",
            experience or "",
        )
    )
    return hashlib.md5(raw.encode("utf-8")).hexdigest()
