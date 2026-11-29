"""抓取层行为：限速前置、退避重试、403/风控不重试。"""

from __future__ import annotations

import unittest
from unittest import mock

import requests

from crawler.config.settings import Settings
from crawler.fetcher.http_client import HttpFetcher
from crawler.fetcher.rate_limiter import RateLimiter


class FakeResponse:
    def __init__(self, status_code: int, text: str = "") -> None:
        self.status_code = status_code
        self.text = text
        self.apparent_encoding = "utf-8"
        self.encoding = "utf-8"


class FakeSession:
    def __init__(self, responses) -> None:
        self._responses = list(responses)
        self.calls = 0

    def get(self, url, headers=None, timeout=None):
        self.calls += 1
        item = self._responses.pop(0) if self._responses else FakeResponse(500)
        if isinstance(item, Exception):
            raise item
        return item


def build_fetcher(session: FakeSession) -> HttpFetcher:
    settings = Settings(
        retry_times=3,
        rate_min_interval=0.0,
        rate_max_interval=0.0,
        connect_timeout=1.0,
        read_timeout=1.0,
    )
    fetcher = HttpFetcher(
        limiter=RateLimiter(0.0, 0.0),
        settings=settings,
    )
    fetcher._session = session  # 替换真实会话，避免出网
    return fetcher


class HttpFetcherTest(unittest.TestCase):
    def test_success_returns_html(self) -> None:
        session = FakeSession([FakeResponse(200, '<article data-source-id="1">x</article>')])
        result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertTrue(result.ok)
        self.assertEqual(result.status, 200)
        self.assertIn("data-source-id", result.html)
        self.assertEqual(session.calls, 1)

    def test_500_is_retried_three_times_with_backoff(self) -> None:
        session = FakeSession([FakeResponse(500), FakeResponse(502), FakeResponse(503)])
        with mock.patch("crawler.fetcher.http_client.time.sleep") as sleep:
            result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertFalse(result.ok)
        self.assertEqual(session.calls, 3)
        # 1s / 2s / 4s 退避
        self.assertEqual([c.args[0] for c in sleep.call_args_list], [1, 2, 4])

    def test_403_is_not_retried(self) -> None:
        session = FakeSession([FakeResponse(403), FakeResponse(200, "should not reach")])
        with mock.patch("crawler.fetcher.http_client.time.sleep") as sleep:
            result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertFalse(result.ok)
        self.assertEqual(result.error, "HTTP 403")
        self.assertEqual(session.calls, 1)
        sleep.assert_not_called()

    def test_429_is_not_retried(self) -> None:
        session = FakeSession([FakeResponse(429)])
        result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertFalse(result.ok)
        self.assertEqual(session.calls, 1)

    def test_captcha_page_is_treated_as_blocked(self) -> None:
        session = FakeSession([FakeResponse(200, "<html>请输入验证码后继续访问</html>")])
        result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertFalse(result.ok)
        self.assertEqual(result.error, "BLOCKED")
        self.assertEqual(session.calls, 1)

    def test_network_error_is_retried_then_fails(self) -> None:
        session = FakeSession([
            requests.ConnectionError("boom"),
            requests.Timeout("slow"),
            requests.ConnectionError("boom"),
        ])
        with mock.patch("crawler.fetcher.http_client.time.sleep"):
            result = build_fetcher(session).fetch("http://example.test/list", "demo")

        self.assertFalse(result.ok)
        self.assertEqual(session.calls, 3)

    def test_rate_limiter_called_before_each_request(self) -> None:
        session = FakeSession([FakeResponse(200, "ok")])
        fetcher = build_fetcher(session)
        limiter = mock.Mock()
        fetcher._limiter = limiter

        fetcher.fetch("http://example.test/list", "demo")

        limiter.acquire.assert_called_once_with("demo")


if __name__ == "__main__":
    unittest.main()
