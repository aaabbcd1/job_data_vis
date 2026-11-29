"""cron 解析测试。"""

import unittest
from datetime import datetime

from crawler.scheduler import cue


class CronTest(unittest.TestCase):
    def test_daily(self):
        base = datetime(2026, 11, 28, 3, 0)
        self.assertEqual(cue.next_run("0 2 * * *", base), datetime(2026, 11, 29, 2, 0))

    def test_step(self):
        base = datetime(2026, 11, 28, 10, 7)
        self.assertEqual(cue.next_run("*/15 * * * *", base), datetime(2026, 11, 28, 10, 15))

    def test_invalid(self):
        with self.assertRaises(cue.CronError):
            cue.next_run("0 2 * *", datetime.now())

    def test_weekday(self):
        base = datetime(2026, 11, 28, 12, 0)  # 周六
        nxt = cue.next_run("30 2 * * 1", base)  # 周一 02:30
        self.assertEqual(nxt, datetime(2026, 11, 30, 2, 30))


if __name__ == "__main__":
    unittest.main()
