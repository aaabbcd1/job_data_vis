import { defineStore } from 'pinia'

/**
 * 全局筛选唯一数据源。面板只读该 store，不得各自持有查询参数副本。
 */
export const useFilterStore = defineStore('filter', {
  state: () => ({
    range: 30,
    cities: [],
    education: '',
    experience: '',
    salaryMin: null,
    salaryMax: null,
    keyword: '',
    skillId: null,
    jobCategory: ''
  }),
  getters: {
    query: (state) => ({
      range: state.range,
      cities: [...state.cities].sort().join(','),
      education: state.education || undefined,
      experience: state.experience || undefined,
      salaryMin: state.salaryMin ?? undefined,
      salaryMax: state.salaryMax ?? undefined,
      keyword: state.keyword || undefined,
      skillId: state.skillId ?? undefined,
      jobCategory: state.jobCategory || undefined
    }),
    activeCount: (state) => [
      state.cities.length > 0,
      Boolean(state.education),
      Boolean(state.experience),
      state.salaryMin != null,
      state.salaryMax != null,
      Boolean(state.keyword),
      state.skillId != null,
      Boolean(state.jobCategory)
    ].filter(Boolean).length
  },
  actions: {
    apply(patch) {
      this.$patch(patch)
      this.syncToUrl()
    },
    reset() {
      this.$reset()
      this.syncToUrl()
    },
    toggleCity(code) {
      const next = this.cities.includes(code)
        ? this.cities.filter((item) => item !== code)
        : [...this.cities, code]
      this.apply({ cities: next })
    },
    syncToUrl() {
      const params = Object.entries(this.query)
        .filter(([, value]) => value !== undefined && value !== '' && value !== null)
        .map(([key, value]) => `${key}=${encodeURIComponent(value)}`)
        .join('&')
      const target = params ? `?${params}` : window.location.pathname
      window.history.replaceState(null, '', target)
    },
    hydrateFromUrl() {
      const params = new URLSearchParams(window.location.search)
      this.$patch({
        range: Number(params.get('range')) || 30,
        cities: params.get('cities') ? params.get('cities').split(',').filter(Boolean) : [],
        education: params.get('education') || '',
        experience: params.get('experience') || '',
        salaryMin: params.get('salaryMin') ? Number(params.get('salaryMin')) : null,
        salaryMax: params.get('salaryMax') ? Number(params.get('salaryMax')) : null,
        keyword: params.get('keyword') || '',
        skillId: params.get('skillId') ? Number(params.get('skillId')) : null,
        jobCategory: params.get('jobCategory') || ''
      })
    }
  }
})
