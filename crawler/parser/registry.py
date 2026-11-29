"""解析器注册表：source -> BaseParser 实例。"""

from __future__ import annotations

from crawler.parser.base import BaseParser

_REGISTRY: dict[str, BaseParser] = {}


def register(parser_cls: type[BaseParser]) -> type[BaseParser]:
    """类装饰器：按 source 注册解析器。"""
    instance = parser_cls()
    _REGISTRY[parser_cls.source] = instance
    return parser_cls


def get(source: str) -> BaseParser:
    parser = _REGISTRY.get(source)
    if parser is None:
        raise KeyError(f"未注册的解析器: {source}")
    return parser


def all_sources() -> list[str]:
    return sorted(_REGISTRY)
