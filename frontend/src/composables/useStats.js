import { onBeforeUnmount, reactive, watch } from 'vue'
import { useFilterStore } from '@/stores/filter'
import {
  getCategory,
  getCity,
  getEducation,
  getOverview,
  getSalary,
  getSalaryFactor,
  getSkills,
  getTrend
} from '@/api/stats'

const KEYS = ['overview', 'salary', 'city', 'skills', 'edu', 'category', 'trend', 'factor']
const DEBOUNCE_MS = 300

/**
 * 首屏 8 个面板并行加载；切换筛选时 abort 上一轮请求并用 seq 丢弃过期响应。
 */
export function useStats() {
  const filterStore = useFilterStore()
  const data = reactive(Object.fromEntries(KEYS.map((key) => [key, null])))
  const loading = reactive(Object.fromEntries(KEYS.map((key) => [key, false])))
  const errors = reactive(Object.fromEntries(KEYS.map((key) => [key, ''])))

  let controller = null
  let seq = 0
  let timer = null

  async function load(key, fetcher, params, signal, currentSeq) {
    loading[key] = true
    errors[key] = ''
    try {
      const result = await fetcher(params, signal)
      if (currentSeq !== seq) return
      data[key] = result
    } catch (error) {
      if (error?.code === 'ERR_CANCELED' || error?.name === 'CanceledError') return
      if (currentSeq === seq) errors[key] = error?.message || '加载失败'
    } finally {
      if (currentSeq === seq) loading[key] = false
    }
  }

  function refresh() {
    controller?.abort()
    controller = new AbortController()
    seq += 1
    const currentSeq = seq
    const signal = controller.signal
    const params = { ...filterStore.query }
    load('overview', getOverview, params, signal, currentSeq)
    load('salary', getSalary, params, signal, currentSeq)
    load('city', getCity, params, signal, currentSeq)
    load('skills', getSkills, params, signal, currentSeq)
    load('edu', getEducation, params, signal, currentSeq)
    load('category', getCategory, params, signal, currentSeq)
    load('trend', getTrend, params, signal, currentSeq)
    load('factor', getSalaryFactor, params, signal, currentSeq)
  }

  function schedule() {
    clearTimeout(timer)
    timer = setTimeout(refresh, DEBOUNCE_MS)
  }

  watch(() => filterStore.query, schedule, { deep: true })
  onBeforeUnmount(() => {
    controller?.abort()
    clearTimeout(timer)
  })

  return { data, loading, errors, refresh }
}
