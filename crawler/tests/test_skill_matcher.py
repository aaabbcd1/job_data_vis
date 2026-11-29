"""技能匹配与指纹测试。"""

import unittest

from crawler.cleaner.fingerprint import content_hash
from crawler.cleaner.skill_matcher import SkillDef, SkillMatcher


def matcher():
    return SkillMatcher(
        [
            SkillDef(1, "Java", aliases=("jdk",)),
            SkillDef(2, "JavaScript", aliases=("js",)),
            SkillDef(3, "C++", match_mode="SUB"),
            SkillDef(4, "C#", match_mode="SUB"),
            SkillDef(5, "数据分析"),
            SkillDef(6, "数据挖掘"),
            SkillDef(7, "Spring Boot", aliases=("springboot",)),
            SkillDef(8, "Spring Cloud", aliases=("springcloud",)),
        ]
    )


class SkillMatcherTest(unittest.TestCase):
    def test_java_not_javascript(self):
        hits = dict(matcher().match("熟悉JavaScript和Java，有JDK经验"))
        self.assertEqual(hits.get(1), 2)
        self.assertEqual(hits.get(2), 1)

    def test_symbols(self):
        hits = dict(matcher().match("掌握C++与C#"))
        self.assertIn(3, hits)
        self.assertIn(4, hits)

    def test_spring_boundary(self):
        hits = dict(matcher().match("使用 Spring Boot 开发，了解 Spring Cloud"))
        self.assertIn(7, hits)
        self.assertIn(8, hits)

    def test_chinese_alias(self):
        hits = dict(matcher().match("负责数据分析与数据挖掘"))
        self.assertIn(5, hits)
        self.assertIn(6, hits)

    def test_weight_cap(self):
        hits = dict(matcher().match("java " * 20))
        self.assertLessEqual(hits[1], 10)


class FingerprintTest(unittest.TestCase):
    def test_stable_for_whitespace(self):
        a = content_hash("Java 开发工程师   ", "XX科技", "330100", 15000, 25000, "3-5年")
        b = content_hash("Java 开发工程师", "XX科技 ", "330100", 15000, 25000, "3-5年")
        self.assertEqual(a, b)

    def test_case_insensitive(self):
        a = content_hash("JAVA工程师", "XX科技", "330100", 15000, 25000, "3-5年")
        b = content_hash("java工程师", "xx科技", "330100", 15000, 25000, "3-5年")
        self.assertEqual(a, b)

    def test_missing_salary_and_experience(self):
        a = content_hash("数据分析师", "YY公司", None, None, None, None)
        b = content_hash("数据分析师", "YY公司", None, None, None, None)
        self.assertEqual(a, b)
        self.assertEqual(len(a), 32)

    def test_different_fields(self):
        a = content_hash("数据分析师", "YY公司", "330100", 10000, 20000, "1-3年")
        b = content_hash("数据分析师", "YY公司", "330100", 10000, 20000, "3-5年")
        self.assertNotEqual(a, b)


if __name__ == "__main__":
    unittest.main()
