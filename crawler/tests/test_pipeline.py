"""清洗管道与解析器集成测试（固定 HTML 快照，不依赖外网）。"""

import unittest

from crawler.cleaner.normalizer import CityIndex
from crawler.cleaner.pipeline import CleanPipeline
from crawler.cleaner.skill_matcher import SkillDef, SkillMatcher
from crawler.parser.base import ParseError
from crawler.parser.generic_list import GenericListParser
from crawler.parser.offline_sample import FIXTURE, OfflineSampleParser

CITIES = [
    {"code": "110100", "name": "北京市", "short_name": "北京", "level": 2, "parent_code": "110000"},
    {"code": "310100", "name": "上海市", "short_name": "上海", "level": 2, "parent_code": "310000"},
    {"code": "330100", "name": "杭州市", "short_name": "杭州", "level": 2, "parent_code": "330000"},
    {"code": "440300", "name": "深圳市", "short_name": "深圳", "level": 2, "parent_code": "440000"},
    {"code": "440100", "name": "广州市", "short_name": "广州", "level": 2, "parent_code": "440000"},
    {"code": "510100", "name": "成都市", "short_name": "成都", "level": 2, "parent_code": "510000"},
    {"code": "110105", "name": "朝阳区", "short_name": "朝阳", "level": 3, "parent_code": "110100"},
    {"code": "330110", "name": "余杭区", "short_name": "余杭", "level": 3, "parent_code": "330100"},
]

SKILLS = [
    SkillDef(1, "Java", aliases=("jdk",)),
    SkillDef(2, "Spring Boot"),
    SkillDef(3, "MySQL"),
    SkillDef(4, "Python"),
    SkillDef(5, "数据分析"),
    SkillDef(6, "Vue"),
    SkillDef(7, "Kubernetes"),
]


class ParserTest(unittest.TestCase):
    def test_fixture_parse(self):
        html = FIXTURE.read_text(encoding="utf-8")
        jobs = GenericListParser().parse_list(html)
        self.assertEqual(len(jobs), 12)
        self.assertEqual(jobs[0].title, "Java开发工程师")
        self.assertEqual(jobs[0].salary_text, "15-25K·14薪")

    def test_offline_page_prefix(self):
        html = FIXTURE.read_text(encoding="utf-8") + "<!--page:3-->"
        jobs = OfflineSampleParser().parse_list(html)
        self.assertTrue(all(j.source_id.startswith("off-3-") for j in jobs))
        self.assertTrue(all(j.source == "offline_sample" for j in jobs))

    def test_empty_page(self):
        with self.assertRaises(ParseError):
            GenericListParser().parse_list("<html><body>验证码</body></html>")


class PipelineTest(unittest.TestCase):
    def setUp(self):
        self.pipeline = CleanPipeline(CityIndex(CITIES), SkillMatcher(SKILLS))
        self.jobs = OfflineSampleParser().parse_list(FIXTURE.read_text(encoding="utf-8"))

    def test_salary_and_skills(self):
        record, issues = self.pipeline.run(self.jobs[0])
        self.assertIsNotNone(record)
        self.assertEqual(record.salary_min, 15000)
        self.assertEqual(record.salary_max, 25000)
        self.assertEqual(record.salary_months, 14)
        self.assertEqual(record.city_code, "330100")
        self.assertEqual(record.district, "余杭区")
        self.assertEqual(record.job_category, "后端")
        skill_ids = {sid for sid, _ in record.skills}
        self.assertIn(1, skill_ids)
        self.assertIn(2, skill_ids)
        self.assertEqual(record.salary_unknown, False)
        self.assertEqual(len(record.content_hash), 32)

    def test_negotiable(self):
        record, _ = self.pipeline.run(self.jobs[4])
        self.assertIsNotNone(record)
        self.assertTrue(record.salary_unknown)
        self.assertIsNone(record.salary_min)
        self.assertIsNone(record.salary_median)
        self.assertEqual(record.city_code, "510100")

    def test_missing_title_rejected(self):
        job = self.jobs[0]
        job.title = "   "
        record, issues = self.pipeline.run(job)
        self.assertIsNone(record)
        self.assertTrue(any(i.code == "TITLE_MISSING" for i in issues))

    def test_unknown_city_degrades(self):
        job = self.jobs[0]
        job.city_text = "上海路"
        record, issues = self.pipeline.run(job)
        self.assertIsNotNone(record)
        self.assertIsNone(record.city_code)
        self.assertTrue(any(i.code == "CITY_UNMATCHED" for i in issues))

    def test_description_truncated(self):
        job = self.jobs[0]
        job.desc = "描述" * 400
        record, _ = self.pipeline.run(job)
        self.assertLessEqual(len(record.description), 500)


if __name__ == "__main__":
    unittest.main()
