import { defineStore } from 'pinia'

// 与 deploy/mysql/init/02-dict.sql 保持一致，字典变更时同步两处
export const CITIES = [
  { code: '110100', name: '北京' }, { code: '310100', name: '上海' },
  { code: '440300', name: '深圳' }, { code: '440100', name: '广州' },
  { code: '330100', name: '杭州' }, { code: '320100', name: '南京' },
  { code: '320500', name: '苏州' }, { code: '330200', name: '宁波' },
  { code: '510100', name: '成都' }, { code: '420100', name: '武汉' },
  { code: '430100', name: '长沙' }, { code: '610100', name: '西安' },
  { code: '410100', name: '郑州' }, { code: '370100', name: '济南' },
  { code: '370200', name: '青岛' }, { code: '340100', name: '合肥' },
  { code: '350100', name: '福州' }, { code: '350200', name: '厦门' },
  { code: '210100', name: '沈阳' }, { code: '320200', name: '无锡' },
  { code: '120100', name: '天津' }, { code: '500100', name: '重庆' },
  { code: '441900', name: '东莞' }, { code: '440600', name: '佛山' }
]

export const EDUCATIONS = ['不限', '大专', '本科', '硕士', '博士']
export const EXPERIENCES = ['不限', '应届及以下', '1-3年', '3-5年', '5-10年', '10年以上']
export const CATEGORIES = ['算法', '数据', '后端', '前端', '测试', '运维', '产品', '设计', '运营', '其他']

export const useMetaStore = defineStore('meta', {
  state: () => ({
    cities: CITIES,
    educations: EDUCATIONS,
    experiences: EXPERIENCES,
    categories: CATEGORIES,
    cityColors: Object.fromEntries(CITIES.map((city, index) => [city.name, palette[index % palette.length]]))
  })
})

const palette = ['#2E5C9A', '#3E8E7E', '#C58B3A', '#8A5A9E', '#B5544C', '#4D7EA8', '#6B8E23']
