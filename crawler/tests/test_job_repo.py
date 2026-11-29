"""入库层：三层去重中的指纹去重与幂等写入语义。"""

from __future__ import annotations

import unittest

from crawler.cleaner.pipeline import JobRecord
from crawler.repository.job_repo import JobRepository


def make_record(source_id: str = "off-1-1001", content_hash: str = "h1") -> JobRecord:
    return JobRecord(
        source="offline_sample",
        source_id=source_id,
        title="数据分析师",
        company_name="示例科技",
        company_size="100-499",
        industry="互联网",
        city_code="330100",
        district=None,
        salary_min=15000,
        salary_max=25000,
        salary_median=20000,
        salary_months=14,
        salary_unknown=False,
        education="本科",
        experience="3-5年",
        job_category="数据",
        description="负责指标体系",
        publish_date=None,
        content_hash=content_hash,
        skills=[(9, 1), (29, 2), (31, 3)],
    )


class FakeCursor:
    def __init__(self, conn: "FakeConn") -> None:
        self._conn = conn
        self.rowcount = 0
        self._one = None

    def execute(self, sql, params=None):
        normalized = " ".join(sql.split())
        self._conn.statements.append(normalized)
        self._one = None
        if normalized.startswith("SELECT id, source_id FROM job_info"):
            self._one = self._conn.fingerprint_row
            self.rowcount = 1 if self._one else 0
        elif normalized.startswith("INSERT INTO job_info"):
            self.rowcount = self._conn.upsert_rowcount
        elif normalized.startswith("SELECT id FROM job_info"):
            self._one = self._conn.id_row
            self.rowcount = 1 if self._one else 0
        else:
            self.rowcount = 0
        return self.rowcount

    def fetchone(self):
        return self._one

    def executemany(self, sql, seq):
        self._conn.bulk.append((sql, list(seq)))
        self.rowcount = len(list(seq))

    def close(self):
        pass


class FakeConn:
    def __init__(self) -> None:
        self.statements: list[str] = []
        self.bulk: list[tuple[str, list]] = []
        self.fingerprint_row = None
        self.id_row = {"id": 11}
        self.upsert_rowcount = 1
        self.commits = 0

    def cursor(self):
        return FakeCursor(self)

    def commit(self):
        self.commits += 1

    def rollback(self):
        pass


class JobRepositoryTest(unittest.TestCase):
    def test_new_job_is_counted_as_inserted(self) -> None:
        conn = FakeConn()
        result = JobRepository(conn).upsert(make_record())

        self.assertTrue(result.inserted)
        self.assertFalse(result.duplicate)
        self.assertEqual(result.job_id, 11)
        self.assertEqual(len(conn.bulk), 1)
        self.assertEqual(len(conn.bulk[0][1]), 3)

    def test_existing_job_is_update_not_inserted(self) -> None:
        conn = FakeConn()
        conn.upsert_rowcount = 2  # ON DUPLICATE KEY UPDATE 命中

        result = JobRepository(conn).upsert(make_record())

        self.assertFalse(result.inserted)
        self.assertEqual(result.job_id, 11)

    def test_unchanged_row_is_not_counted_as_inserted(self) -> None:
        conn = FakeConn()
        conn.upsert_rowcount = 0

        result = JobRepository(conn).upsert(make_record())

        self.assertFalse(result.inserted)

    def test_fingerprint_conflict_keeps_first_record(self) -> None:
        conn = FakeConn()
        conn.fingerprint_row = {"id": 7, "source_id": "another-source-id"}

        result = JobRepository(conn).upsert(make_record())

        self.assertTrue(result.duplicate)
        self.assertEqual(result.job_id, 7)
        self.assertFalse(any(s.startswith("INSERT INTO job_info") for s in conn.statements))
        self.assertEqual(conn.bulk, [])

    def test_same_source_id_is_not_treated_as_fingerprint_duplicate(self) -> None:
        conn = FakeConn()
        conn.fingerprint_row = {"id": 11, "source_id": "off-1-1001"}

        result = JobRepository(conn).upsert(make_record())

        self.assertFalse(result.duplicate)
        self.assertTrue(any(s.startswith("INSERT INTO job_info") for s in conn.statements))

    def test_skills_are_deleted_before_insert(self) -> None:
        conn = FakeConn()
        JobRepository(conn).upsert(make_record())

        delete_idx = next(i for i, s in enumerate(conn.statements) if s.startswith("DELETE FROM job_skill"))
        insert_idx = next(i for i, s in enumerate(conn.statements) if s.startswith("INSERT INTO job_info"))
        self.assertLess(insert_idx, delete_idx)
        self.assertEqual(conn.commits, 1)


if __name__ == "__main__":
    unittest.main()
