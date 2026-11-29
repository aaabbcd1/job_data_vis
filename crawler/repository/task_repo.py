"""采集任务与游标读写。

crawl_task 是任务状态的唯一真相，Redis 仅作加速与信令。
"""

from __future__ import annotations

import random
from datetime import datetime

from crawler.repository.db import read, transaction


class TaskRepository:
    def __init__(self, conn) -> None:
        self._conn = conn

    # ---------- 任务 ----------
    def get(self, task_id: int) -> dict | None:
        with read(self._conn) as cur:
            cur.execute(
                "SELECT t.*, c.keyword AS cfg_keyword, c.city_code AS cfg_city, "
                "c.max_page AS cfg_max_page, c.source AS cfg_source "
                "FROM crawl_task t LEFT JOIN crawl_config c ON c.id = t.config_id "
                "WHERE t.id = %s",
                (task_id,),
            )
            return cur.fetchone()

    def has_active_task(self, config_id: int) -> bool:
        with read(self._conn) as cur:
            cur.execute(
                "SELECT 1 FROM crawl_task WHERE config_id = %s "
                "AND status IN ('PENDING','RUNNING') LIMIT 1",
                (config_id,),
            )
            return cur.fetchone() is not None

    def pending_ids(self, limit: int = 5) -> list[int]:
        with read(self._conn) as cur:
            cur.execute(
                "SELECT id FROM crawl_task WHERE status = 'PENDING' "
                "ORDER BY created_at LIMIT %s",
                (limit,),
            )
            return [int(r["id"]) for r in cur.fetchall()]

    def mark_running(self, task_id: int, page_total: int) -> None:
        with transaction(self._conn) as cur:
            cur.execute(
                "UPDATE crawl_task SET status='RUNNING', start_time=NOW(), "
                "heartbeat_time=NOW(), page_total=%s WHERE id=%s AND status='PENDING'",
                (page_total, task_id),
            )

    def heartbeat(self, task_id: int) -> None:
        with transaction(self._conn) as cur:
            cur.execute("UPDATE crawl_task SET heartbeat_time=NOW() WHERE id=%s", (task_id,))

    def finish(
        self,
        task_id: int,
        status: str,
        page_done: int,
        fetched: int,
        saved: int,
        failed: int,
        error_msg: str | None = None,
    ) -> None:
        with transaction(self._conn) as cur:
            cur.execute(
                "UPDATE crawl_task SET status=%s, end_time=NOW(), heartbeat_time=NOW(), "
                "page_done=%s, fetched_count=%s, saved_count=%s, fail_count=%s, error_msg=%s "
                "WHERE id=%s",
                (status, page_done, fetched, saved, failed, (error_msg or "")[:500] or None, task_id),
            )

    def fail_zombies(self, minutes: int = 10) -> int:
        with transaction(self._conn) as cur:
            return cur.execute(
                "UPDATE crawl_task SET status='FAILED', end_time=NOW(), "
                "error_msg='心跳超时，任务判定为僵尸' "
                "WHERE status='RUNNING' AND (heartbeat_time IS NULL OR "
                "heartbeat_time < NOW() - INTERVAL %s MINUTE)",
                (minutes,),
            )

    # ---------- 游标 ----------
    def load_cursor(self, task_id: int) -> dict | None:
        with read(self._conn) as cur:
            cur.execute("SELECT * FROM crawl_cursor WHERE task_id = %s", (task_id,))
            return cur.fetchone()

    def save_cursor(self, task_id: int, keyword_index: int, keyword: str, page_no: int) -> None:
        with transaction(self._conn) as cur:
            cur.execute(
                "INSERT INTO crawl_cursor (task_id, keyword_index, keyword, page_no) "
                "VALUES (%s,%s,%s,%s) ON DUPLICATE KEY UPDATE "
                "keyword_index=VALUES(keyword_index), keyword=VALUES(keyword), page_no=VALUES(page_no)",
                (task_id, keyword_index, keyword, page_no),
            )

    # ---------- 配置 ----------
    def enabled_configs(self) -> list[dict]:
        with read(self._conn) as cur:
            cur.execute("SELECT * FROM crawl_config WHERE enabled = 1 ORDER BY id")
            return list(cur.fetchall())

    def create_task(self, config: dict, task_no: str, trigger_type: str = "CRON") -> int:
        with transaction(self._conn) as cur:
            cur.execute(
                "INSERT INTO crawl_task (task_no, config_id, source, trigger_type, status) "
                "VALUES (%s,%s,%s,%s,'PENDING')",
                (task_no, config["id"], config["source"], trigger_type),
            )
            return int(cur.lastrowid)

    @staticmethod
    def new_task_no() -> str:
        # 加随机后缀，避免同一秒为多个配置生成重复任务号
        return "T" + datetime.now().strftime("%Y%m%d%H%M%S") + f"{random.randint(0, 9999):04d}"
