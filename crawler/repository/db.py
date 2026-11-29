"""MySQL 连接与事务辅助。"""

from __future__ import annotations

from contextlib import contextmanager
from typing import Iterator

import pymysql
from pymysql.cursors import DictCursor

from crawler.config.settings import settings

# 采集进程必须能立刻看到服务层刚插入的 PENDING 任务。
# 默认 REPEATABLE READ 下，未提交的只读语句会沿用旧快照，导致新任务"看不见"，
# 只能等下一次写事务提交后才被兜底扫描发现，因此显式改为 READ COMMITTED。
_ISOLATION_INIT = "SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED"


def connect() -> pymysql.connections.Connection:
    return pymysql.connect(
        **settings.mysql_kwargs,
        cursorclass=DictCursor,
        autocommit=False,
        init_command=_ISOLATION_INIT,
    )


@contextmanager
def transaction(conn: pymysql.connections.Connection) -> Iterator[DictCursor]:
    """开启事务并返回游标；异常回滚，成功提交。"""
    cursor = conn.cursor()
    try:
        yield cursor
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    finally:
        cursor.close()


@contextmanager
def read(conn: pymysql.connections.Connection) -> Iterator[DictCursor]:
    """只读查询；结束后结束事务，释放快照，避免长期占用旧读视图。"""
    cursor = conn.cursor()
    try:
        yield cursor
    except Exception:
        conn.rollback()
        raise
    else:
        conn.commit()
    finally:
        cursor.close()
