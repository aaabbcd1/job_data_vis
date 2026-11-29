"""HTTP 抓取：会话复用、超时、退避重试、限速。

设计依据：系统设计文档 3.4。403/验证码不重试；单页失败不抛到任务层。
"""

from __future__ import annotations

import logging
import time
from dataclasses import dataclass

import requests

from crawler.config.settings import Settings, settings as default_settings
from crawler.fetcher.rate_limiter import RateLimiter
from crawler.fetcher.ua_pool import UaPool

log = logging.getLogger(__name__)


class FetchError(Exception):
    """网络层不可恢复错误。"""


@dataclass
class FetchResult:
    ok: bool
    url: str
    status: int = 0
    html: str = ""
    error: str = ""


NO_RETRY_STATUS = {400, 401, 403, 404, 429}
# 风控页常以 200 返回，需按内容特征识别，命中后不再重试（重试只会加深封禁）
BLOCK_HINTS = ("验证码", "访问过于频繁", "请稍后再试", "安全验证", "captcha", "access denied")
BLOCK_PAGE_MAX_LEN = 5000


def _looks_blocked(text: str) -> bool:
    """只按风控特征词判定，避免把合法的空结果页误判为拦截。"""
    if not text or len(text) > BLOCK_PAGE_MAX_LEN:
        return False
    lowered = text.lower()
    return any(hint.lower() in lowered for hint in BLOCK_HINTS)


class HttpFetcher:
    def __init__(
        self,
        limiter: RateLimiter | None = None,
        ua_pool: UaPool | None = None,
        settings: Settings = default_settings,
    ) -> None:
        self._limiter = limiter or RateLimiter(settings.rate_min_interval, settings.rate_max_interval)
        self._ua_pool = ua_pool or UaPool()
        self._settings = settings
        self._session = requests.Session()

    def fetch(self, url: str, source: str) -> FetchResult:
        self._limiter.acquire(source)
        headers = {
            "User-Agent": self._ua_pool.pick(source),
            "Accept": "text/html,application/xhtml+xml",
            "Accept-Language": "zh-CN,zh;q=0.9",
        }
        last_error = ""
        for attempt in range(1, self._settings.retry_times + 1):
            try:
                resp = self._session.get(
                    url,
                    headers=headers,
                    timeout=(self._settings.connect_timeout, self._settings.read_timeout),
                )
            except requests.RequestException as exc:
                last_error = str(exc)
                log.warning("fetch failed url=%s attempt=%s error=%s", url, attempt, last_error)
                time.sleep(2 ** (attempt - 1))
                continue

            if resp.status_code == 200:
                resp.encoding = resp.apparent_encoding or "utf-8"
                text = resp.text
                if _looks_blocked(text):
                    log.warning("fetch blocked url=%s len=%s", url, len(text))
                    return FetchResult(ok=False, url=url, status=200, error="BLOCKED")
                return FetchResult(ok=True, url=url, status=200, html=text)
            if resp.status_code in NO_RETRY_STATUS:
                # 403/429 说明已触发风控，重试只会加深封禁
                return FetchResult(
                    ok=False, url=url, status=resp.status_code, error=f"HTTP {resp.status_code}"
                )
            last_error = f"HTTP {resp.status_code}"
            time.sleep(2 ** (attempt - 1))

        return FetchResult(ok=False, url=url, error=last_error or "UNKNOWN")
