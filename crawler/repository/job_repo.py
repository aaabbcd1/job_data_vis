"""职位入库：三层去重 + 幂等写入。

设计依据：系统设计文档 3.7。写入顺序：upsert job_info -> 先删后插 job_skill。
"""

from __future__ import annotations

import logging
from dataclasses import dataclass

from crawler.cleaner.pipeline import JobRecord
from crawler.repository.db import transaction

log = logging.getLogger(__name__)

_UPSERT_SQL = """
INSERT INTO job_info
  (source, source_id, title, company_name, company_size, industry, city_code, district,
   salary_min, salary_max, salary_median, salary_months, salary_unknown,
   education, experience, job_category, description, publish_date,
   first_crawl_time, last_crawl_time, content_hash, status)
VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,NOW(),NOW(),%s,1)
ON DUPLICATE KEY UPDATE
  title         = VALUES(title),
  company_name  = VALUES(company_name),
  company_size  = VALUES(company_size),
  industry      = VALUES(industry),
  city_code     = VALUES(city_code),
  district      = VALUES(district),
  salary_min    = VALUES(salary_min),
  salary_max    = VALUES(salary_max),
  salary_median = VALUES(salary_median),
  salary_months = VALUES(salary_months),
  salary_unknown= VALUES(salary_unknown),
  education     = VALUES(education),
  experience    = VALUES(experience),
  job_category  = VALUES(job_category),
  description   = VALUES(description),
  publish_date  = VALUES(publish_date),
  content_hash  = VALUES(content_hash),
  last_crawl_time = NOW(),
  status        = 1
"""


@dataclass
class UpsertResult:
    job_id: int | None
    inserted: bool
    duplicate: bool = False


class JobRepository:
    def __init__(self, conn) -> None:
        self._conn = conn

    def upsert(self, record: JobRecord) -> UpsertResult:
        with transaction(self._conn) as cur:
            # L2 指纹去重：指纹相同但 source_id 不同，保留首条，不覆盖
            cur.execute(
                "SELECT id, source_id FROM job_info WHERE content_hash = %s AND status = 1 "
                "ORDER BY id LIMIT 1",
                (record.content_hash,),
            )
            existing = cur.fetchone()
            if existing and existing["source_id"] != record.source_id:
                return UpsertResult(existing["id"], inserted=False, duplicate=True)

            affected = cur.execute(
                _UPSERT_SQL,
                (
                    record.source,
                    record.source_id,
                    record.title,
                    record.company_name,
                    record.company_size,
                    record.industry,
                    record.city_code,
                    record.district,
                    record.salary_min,
                    record.salary_max,
                    record.salary_median,
                    record.salary_months,
                    1 if record.salary_unknown else 0,
                    record.education,
                    record.experience,
                    record.job_category,
                    record.description,
                    record.publish_date,
                    record.content_hash,
                ),
            )
            # MySQL 语义：1=插入，2=更新，0=值未变化。re-crawl 时不能算作新增。
            inserted = affected == 1
            cur.execute(
                "SELECT id FROM job_info WHERE source = %s AND source_id = %s",
                (record.source, record.source_id),
            )
            row = cur.fetchone()
            job_id = int(row["id"]) if row else None
            if job_id is None:
                return UpsertResult(None, inserted=False)

            cur.execute("DELETE FROM job_skill WHERE job_id = %s", (job_id,))
            if record.skills:
                cur.executemany(
                    "INSERT INTO job_skill (job_id, skill_id, weight) VALUES (%s, %s, %s) "
                    "ON DUPLICATE KEY UPDATE weight = VALUES(weight)",
                    [(job_id, sid, weight) for sid, weight in record.skills],
                )
            return UpsertResult(job_id, inserted=inserted)

    def insert_raw(
        self,
        task_id: int,
        source: str,
        page_no: int,
        keyword: str,
        city_code: str | None,
        html: str,
    ) -> int:
        with transaction(self._conn) as cur:
            cur.execute(
                "INSERT INTO job_raw (task_id, source, page_no, keyword, city_code, raw_type, "
                "raw_content, parse_status) VALUES (%s,%s,%s,%s,%s,'HTML',%s,'PENDING')",
                (task_id, source, page_no, keyword, city_code, html),
            )
            return int(cur.lastrowid)

    def mark_raw(self, raw_id: int, status: str, error: str | None = None) -> None:
        with transaction(self._conn) as cur:
            cur.execute(
                "UPDATE job_raw SET parse_status = %s, parse_error = %s WHERE id = %s",
                (status, (error or "")[:500] or None, raw_id),
            )

    def cleanup_raw(self, keep_days: int) -> int:
        """分批清理原始层，避免长事务与大 undo。"""
        total = 0
        while True:
            with transaction(self._conn) as cur:
                affected = cur.execute(
                    "DELETE FROM job_raw WHERE parse_status <> 'FAIL' "
                    "AND crawl_time < NOW() - INTERVAL %s DAY LIMIT 5000",
                    (keep_days,),
                )
            total += affected
            if affected < 5000:
                break
        return total
