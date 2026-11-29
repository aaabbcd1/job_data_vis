"""枚举与城市归一测试。"""

import unittest

from crawler.cleaner import normalizer


def city_rows():
    return [
        {"code": "110100", "name": "北京市", "short_name": "北京", "level": 2, "parent_code": "110000"},
        {"code": "310100", "name": "上海市", "short_name": "上海", "level": 2, "parent_code": "310000"},
        {"code": "330100", "name": "杭州市", "short_name": "杭州", "level": 2, "parent_code": "330000"},
        {"code": "110105", "name": "朝阳区", "short_name": "朝阳", "level": 3, "parent_code": "110100"},
        {"code": "330110", "name": "余杭区", "short_name": "余杭", "level": 3, "parent_code": "330100"},
    ]


class EnumTest(unittest.TestCase):
    def test_education(self):
        self.assertEqual(normalizer.education("统招本科及以上"), "本科")
        self.assertEqual(normalizer.education("硕士研究生"), "硕士")
        self.assertEqual(normalizer.education("学历不限"), "不限")
        self.assertIsNone(normalizer.education("中专"))

    def test_experience(self):
        self.assertEqual(normalizer.experience("经验不限"), "不限")
        self.assertEqual(normalizer.experience("5-10年"), "5-10年")
        self.assertEqual(normalizer.experience("3-5年"), "3-5年")
        self.assertEqual(normalizer.experience("应届毕业生"), "应届及以下")
        self.assertEqual(normalizer.experience("10年以上"), "10年以上")

    def test_company_size(self):
        self.assertEqual(normalizer.company_size("1000-9999人"), "1000-9999")
        self.assertEqual(normalizer.company_size("500-999人"), "500-999")
        self.assertEqual(normalizer.company_size("20人以下"), "<20")

    def test_category_priority(self):
        self.assertEqual(normalizer.category("算法工程师（Python）"), "算法")
        self.assertEqual(normalizer.category("数据分析师"), "数据")
        self.assertEqual(normalizer.category("Java开发工程师"), "后端")
        self.assertEqual(normalizer.category("Vue前端工程师"), "前端")
        self.assertEqual(normalizer.category("UI设计师"), "设计")
        self.assertEqual(normalizer.category("咖啡师"), "其他")


class CityTest(unittest.TestCase):
    def setUp(self):
        self.index = normalizer.CityIndex(city_rows())

    def test_city_with_district(self):
        hit = self.index.match("北京市朝阳区")
        self.assertEqual(hit.city_code, "110100")
        self.assertEqual(hit.district, "朝阳区")

    def test_short_name(self):
        self.assertEqual(self.index.match("杭州").city_code, "330100")

    def test_full_name(self):
        self.assertEqual(self.index.match("浙江省杭州市").city_code, "330100")

    def test_district_reverse(self):
        self.assertEqual(self.index.match("余杭区").city_code, "330100")

    def test_ambiguity(self):
        hit = self.index.match("上海路")
        self.assertIsNone(hit.city_code)
        self.assertFalse(hit.matched)


if __name__ == "__main__":
    unittest.main()
