"""薪资解析测试：覆盖设计文档 8.1 与 11 章的全部向量。"""

import unittest

from crawler.cleaner.salary import parse_salary


class SalaryParserTest(unittest.TestCase):
    def assert_salary(self, text, low, high, median, months=12):
        r = parse_salary(text)
        self.assertFalse(r.unknown, f"{text} 不应为 unknown: {r.issue}")
        self.assertEqual((r.min, r.max, r.median, r.months), (low, high, median, months), text)

    def test_k_range(self):
        self.assert_salary("15-25K", 15000, 25000, 20000)

    def test_months(self):
        self.assert_salary("15-25K·14薪", 15000, 25000, 20000, months=14)

    def test_mixed_unit(self):
        self.assert_salary("8千-1.2万", 8000, 12000, 10000)

    def test_wan_per_month(self):
        self.assert_salary("1.5-2万/月", 15000, 20000, 17500)

    def test_daily(self):
        self.assert_salary("200元/天", 4400, 4400, 4400)

    def test_below(self):
        self.assert_salary("3K以下", 0, 3000, 1500)

    def test_yearly(self):
        self.assert_salary("20-30万/年", 16667, 25000, 20833)

    def test_negotiable(self):
        self.assertTrue(parse_salary("面议").unknown)
        self.assertTrue(parse_salary("薪资面议").unknown)

    def test_min_gt_max(self):
        r = parse_salary("20-15K")
        self.assertTrue(r.unknown)
        self.assertEqual(r.issue, "MIN_GT_MAX")

    def test_over_limit(self):
        r = parse_salary("300K以上")
        self.assertTrue(r.unknown)
        self.assertEqual(r.issue, "OVER_LIMIT")

    def test_above_within_limit(self):
        self.assert_salary("3K以上", 3000, 4500, 3750)

    def test_empty_and_unparsed(self):
        self.assertEqual(parse_salary("").issue, "EMPTY")
        self.assertEqual(parse_salary("待遇优厚").issue, "UNPARSED")


if __name__ == "__main__":
    unittest.main()
