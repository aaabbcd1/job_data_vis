"""解析层：响应 -> list[RawJob]。

在此导入具体解析器，触发 @register 注册。
"""

from crawler.parser.base import BaseParser, ParseError, RawJob  # noqa: F401
from crawler.parser import generic_list, offline_sample  # noqa: F401  (注册副作用)
