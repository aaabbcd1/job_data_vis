"""词典驱动的技能多模匹配。

设计依据：系统设计文档 8.2。一次正则遍历完成全部技能匹配，
用词边界避免 Java 命中 JavaScript、Spring 命中 Spring Boot。
"""

from __future__ import annotations

import re
from dataclasses import dataclass, field

MAX_WEIGHT = 10


@dataclass(frozen=True)
class SkillDef:
    id: int
    name: str
    category: str = ""
    aliases: tuple[str, ...] = field(default_factory=tuple)
    match_mode: str = "WORD"


class SkillMatcher:
    """启动时构建一次总正则；词典变更后重建实例。"""

    def __init__(self, skills: list[SkillDef]) -> None:
        self._pattern, self._group_map, self._id_map = self._build(skills)

    @staticmethod
    def _build(skills: list[SkillDef]) -> tuple[re.Pattern[str] | None, dict[str, str], dict[str, int]]:
        entries: list[tuple[str, str, int]] = []
        for skill in skills:
            for alias in (skill.name, *skill.aliases):
                a = alias.strip().lower()
                if not a:
                    continue
                esc = re.escape(a)
                if skill.match_mode.upper() == "WORD":
                    frag = rf"(?<![a-z0-9]){esc}(?![a-z0-9])"
                else:
                    frag = esc
                entries.append((frag, skill.name, skill.id))
        if not entries:
            return None, {}, {}
        # 长别名优先，避免「Spring Boot」被「Spring」抢先截断
        entries.sort(key=lambda item: len(item[0]), reverse=True)
        pattern = re.compile(
            "|".join(f"(?P<g{i}>{frag})" for i, (frag, _, _) in enumerate(entries)),
            re.I,
        )
        group_map = {f"g{i}": name for i, (_, name, _) in enumerate(entries)}
        id_map = {name: sid for _, name, sid in entries}
        return pattern, group_map, id_map

    def match(self, text: str) -> list[tuple[int, int]]:
        """返回 [(skill_id, weight)]；weight 为该技能所有别名命中次数之和（上限 10）。"""
        if not text or self._pattern is None:
            return []
        counts: dict[str, int] = {}
        for m in self._pattern.finditer(text):
            name = self._group_map.get(m.lastgroup or "")
            if name:
                counts[name] = counts.get(name, 0) + 1
        result = [
            (self._id_map[name], min(count, MAX_WEIGHT))
            for name, count in counts.items()
            if name in self._id_map
        ]
        result.sort(key=lambda item: (-item[1], item[0]))
        return result
