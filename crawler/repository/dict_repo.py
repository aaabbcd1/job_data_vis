"""字典加载：城市与技能。"""

from __future__ import annotations

from crawler.cleaner.skill_matcher import SkillDef
from crawler.repository.db import read


class DictRepository:
    def __init__(self, conn) -> None:
        self._conn = conn

    def load_cities(self) -> list[dict]:
        with read(self._conn) as cur:
            cur.execute(
                "SELECT code, name, short_name, level, parent_code FROM city_dict ORDER BY level, code"
            )
            return list(cur.fetchall())

    def load_skills(self) -> list[SkillDef]:
        with read(self._conn) as cur:
            cur.execute(
                "SELECT id, name, category, aliases, match_mode FROM skill_dict WHERE enabled = 1"
            )
            rows = cur.fetchall()
        skills: list[SkillDef] = []
        for row in rows:
            aliases = tuple(a.strip() for a in (row["aliases"] or "").split(",") if a.strip())
            skills.append(
                SkillDef(
                    id=int(row["id"]),
                    name=row["name"],
                    category=row["category"],
                    aliases=aliases,
                    match_mode=row["match_mode"],
                )
            )
        return skills
