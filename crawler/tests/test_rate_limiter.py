"""限速器：同源最小间隔生效、不同源互不阻塞。"""

from __future__ import annotations

import unittest
from unittest import mock

from crawler.fetcher.rate_limiter import RateLimiter


class VirtualClock:
    def __init__(self) -> None:
        self.now = 0.0
        self.sleeps: list[float] = []

    def monotonic(self) -> float:
        return self.now

    def sleep(self, seconds: float) -> None:
        self.sleeps.append(seconds)
        self.now += seconds


class RateLimiterTest(unittest.TestCase):
    def _patch(self, clock: VirtualClock):
        return (
            mock.patch("crawler.fetcher.rate_limiter.time.monotonic", clock.monotonic),
            mock.patch("crawler.fetcher.rate_limiter.time.sleep", clock.sleep),
            mock.patch("crawler.fetcher.rate_limiter.random.uniform", lambda a, b: 2.0),
        )

    def test_first_request_does_not_wait(self) -> None:
        clock = VirtualClock()
        p1, p2, p3 = self._patch(clock)
        with p1, p2, p3:
            RateLimiter(1.5, 3.5).acquire("source-a")

        self.assertEqual(clock.sleeps, [])

    def test_same_source_waits_full_interval(self) -> None:
        clock = VirtualClock()
        p1, p2, p3 = self._patch(clock)
        with p1, p2, p3:
            limiter = RateLimiter(1.5, 3.5)
            limiter.acquire("source-a")
            limiter.acquire("source-a")
            limiter.acquire("source-a")

        self.assertEqual(clock.sleeps, [2.0, 2.0])
        self.assertAlmostEqual(clock.now, 4.0)

    def test_other_source_is_not_blocked_by_pending_slot(self) -> None:
        clock = VirtualClock()
        p1, p2, p3 = self._patch(clock)
        with p1, p2, p3:
            limiter = RateLimiter(1.5, 3.5)
            limiter.acquire("source-a")
            limiter.acquire("source-b")

        self.assertEqual(clock.sleeps, [])

    def test_elapsed_time_is_deducted_from_wait(self) -> None:
        clock = VirtualClock()
        p1, p2, p3 = self._patch(clock)
        with p1, p2, p3:
            limiter = RateLimiter(1.5, 3.5)
            limiter.acquire("source-a")
            clock.now += 1.2  # 期间已经过 1.2s
            limiter.acquire("source-a")

        self.assertEqual(clock.sleeps, [0.8])


if __name__ == "__main__":
    unittest.main()
