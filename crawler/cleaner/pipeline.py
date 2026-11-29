"""清洗管道编排。

设计依据：系统设计文档 3.6。输入 RawJob，输出 JobRecord + CleanIssue 列表。
本模块不写数据库，也不做并发控制。
"""

from __future__ import annotations

import html as html_lib
import re
from dataclasses import dataclass, field
from datetime import date, datetime

from crawler.cleaner import normalizer
from crawler.cleaner.fingerprint import content_hash
from crawler.cleaner.salary import SalaryResult, parse_salary
from crawler.cleaner.skill_matcher import SkillMatcher
from crawler.parser.base import RawJob

_TAG_RE = re.compile(r"<[^>]+>")
_SPACE_RE = re.compile(r"\s+")
_DESC_LIMIT = 500


@dataclass
class CleanIssue:
    code: str
    field: str
    raw_value: str
    reason: str


@dataclass
class JobRecord:
    source: str
    source_id: str
    title: str
    company_name: str
    company_size: str | None
    industry: str | None
    city_code: str | None
    district: str | None
    salary_min: int | None
    salary_max: int | None
    salary_median: int | None
    salary_months: int
    salary_unknown: bool
    education: str | None
    experience: str | None
    job_category: str
    description: str
    publish_date: date | None
    content_hash: str
    skills: list[tuple[int, int]] = field(default_factory=list)


def clean_text(text: str | None) -> str:
    """去 HTML 标签与实体、压缩空白、去不可见字符。"""
    if not text:
        return ""
    s = html_lib.unescape(text)
    s = _TAG_RE.sub(" ", s)
    s = s.replace("\u200b", "").replace("\xa0", " ")
    return _SPACE_RE.sub(" ", s).strip()


def _parse_date(text: str | None) -> date | None:
    if not text:
        return None
    for fmt in ("%Y-%m-%d", "%Y/%m/%d", "%Y.%m.%d", "%Y年%m月%d日"):
        try:
            return datetime.strptime(text.strip(), fmt).date()
        except ValueError:
            continue
    m = re.search(r"(\d{4})[-/.年](\d{1,2})[-/.月](\d{1,2})", text)
    if m:
        try:
            return date(int(m.group(1)), int(m.group(2)), int(m.group(3)))
        except ValueError:
            return None
    return None


class CleanPipeline:
    """字段标准化编排器。"""

    def __init__(self, city_index: normalizer.CityIndex, skill_matcher: SkillMatcher) -> None:
        self._cities = city_index
        self._skills = skill_matcher

    def run(self, raw: RawJob) -> tuple[JobRecord | None, list[CleanIssue]]:
        issues: list[CleanIssue] = []
        title = clean_text(raw.title)
        company = clean_text(raw.company)
        source_id = (raw.source_id or "").strip()

        if not title:
            issues.append(CleanIssue("TITLE_MISSING", "title", raw.title, "职位名称为空"))
        if not company:
            issues.append(CleanIssue("COMPANY_MISSING", "company", raw.company, "公司名称为空"))
        if not source_id:
            issues.append(CleanIssue("SOURCE_ID_MISSING", "source_id", raw.source_id, "源站ID为空"))
        if issues:
            return None, issues

        salary: SalaryResult = parse_salary(raw.salary_text, extra_job_type(raw))
        if salary.issue:
            issues.append(
                CleanIssue("SALARY_" + salary.issue, "salary", raw.salary_text, "薪资不可用，按面议处理")
            )

        city_text = clean_text(raw.city_text) or clean_text(raw.district_text)
        city = self._cities.match(city_text)
        district = city.district or clean_text(raw.district_text) or None
        if not city.matched:
            issues.append(CleanIssue("CITY_UNMATCHED", "city", city_text, "城市未匹配，置空"))

        edu = normalizer.education(raw.edu_text)
        if edu is None:
            issues.append(CleanIssue("EDU_UNMATCHED", "education", raw.edu_text, "学历未识别"))
        exp = normalizer.experience(raw.exp_text)
        if exp is None:
            issues.append(CleanIssue("EXP_UNMATCHED", "experience", raw.exp_text, "经验未识别"))

        job_category = normalizer.category(title)
        description = clean_text(raw.desc)[:_DESC_LIMIT]
        skills = self._skills.match(f"{title} {description}")
        record = JobRecord(
            source=raw.source,
            source_id=source_id,
            title=title,
            company_name=company,
            company_size=normalizer.company_size(raw.company_size_text),
            industry=clean_text(raw.industry) or None,
            city_code=city.city_code,
            district=district,
            salary_min=salary.min,
            salary_max=salary.max,
            salary_median=salary.median,
            salary_months=salary.months,
            salary_unknown=salary.unknown,
            education=edu,
            experience=exp,
            job_category=job_category,
            description=description,
            publish_date=_parse_date(raw.publish_date_text),
            content_hash=content_hash(
                title, company, city.city_code, salary.min, salary.max, exp
            ),
            skills=skills,
        )
        return record, issues


def extra_job_type(raw: RawJob) -> str:
    """从原始文本推断全职/兼职，用于薪资下限校验。"""
    text = f"{raw.title} {raw.desc} {raw.salary_text}"
    if re.search(r"实习|兼职|日结|小时工", text):
        return "兼职"
    return "全职"
