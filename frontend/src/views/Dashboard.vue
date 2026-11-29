<script setup>
import { computed, onMounted } from 'vue'
import FilterBar from '@/components/layout/FilterBar.vue'
import MetricCard from '@/components/common/MetricCard.vue'
import SalaryHistogram from '@/components/charts/SalaryHistogram.vue'
import CityBar from '@/components/charts/CityBar.vue'
import SkillCloud from '@/components/charts/SkillCloud.vue'
import EduExpPie from '@/components/charts/EduExpPie.vue'
import CategoryTreemap from '@/components/charts/CategoryTreemap.vue'
import TrendLine from '@/components/charts/TrendLine.vue'
import SalaryFactor from '@/components/charts/SalaryFactor.vue'
import { useStats } from '@/composables/useStats'
import { useFilterStore } from '@/stores/filter'
import { formatDateTime, formatMoney, formatNumber, formatPercent } from '@/utils/format'

const filterStore = useFilterStore()
const { data, loading, errors, refresh } = useStats()

onMounted(refresh)

const overview = computed(() => data.overview)
const stale = computed(() => {
  if (!overview.value?.updatedAt) return false
  const updated = new Date(String(overview.value.updatedAt).replace(' ', 'T')).getTime()
  return Date.now() - updated > 48 * 3600 * 1000
})

function onCityClick(code) {
  filterStore.toggleCity(code)
}

function onSkillClick(skillId) {
  filterStore.apply({ skillId })
}

function onCategoryClick(category) {
  filterStore.apply({ jobCategory: category })
}

function onPieClick({ dimension, name }) {
  if (!name || name === '未知') return
  filterStore.apply(dimension === 'education' ? { education: name } : { experience: name })
}
</script>

<template>
  <div class="page">
    <div class="hero">
      <div>
        <h1>招聘市场数据大屏</h1>
        <p>覆盖城市、薪资、技能与岗位结构；所有面板共用同一筛选条件</p>
      </div>
      <div class="hero-meta">
        <span>数据更新：{{ formatDateTime(overview?.updatedAt) }}</span>
        <el-tag v-if="filterStore.skillId" closable type="warning" @close="filterStore.apply({ skillId: null })">
          技能筛选 #{{ filterStore.skillId }}
        </el-tag>
      </div>
    </div>

    <el-alert
      v-if="stale"
      type="warning"
      show-icon
      :closable="false"
      title="数据可能已陈旧：最近一次成功采集超过 48 小时"
      style="margin-bottom: 12px"
    />

    <FilterBar />

    <div class="metrics">
      <MetricCard label="职位总量" :value="formatNumber(overview?.total)" :loading="loading.overview" />
      <MetricCard label="今日新增" :value="formatNumber(overview?.newToday)" :loading="loading.overview" hint="按首次入库时间" />
      <MetricCard label="薪资中位数" :value="formatMoney(overview?.salaryMedian)" :loading="loading.overview" hint="剔除面议与异常值" />
      <MetricCard label="覆盖城市" :value="formatNumber(overview?.cityCount)" :loading="loading.overview" />
      <MetricCard label="招聘公司" :value="formatNumber(overview?.companyCount)" :loading="loading.overview" />
      <MetricCard
        label="最热技能"
        :value="overview?.topSkill?.name || '—'"
        :hint="overview?.topSkill ? `覆盖率 ${formatPercent(overview.topSkill.ratio)}` : ''"
        :loading="loading.overview"
      />
    </div>

    <div class="grid">
      <SalaryHistogram :data="data.salary" :loading="loading.salary" :error="errors.salary" @retry="refresh" />
      <CityBar :data="data.city" :loading="loading.city" :error="errors.city" @city-click="onCityClick" @retry="refresh" />
      <SkillCloud :data="data.skills" :loading="loading.skills" :error="errors.skills" @skill-click="onSkillClick" @retry="refresh" />
      <EduExpPie :data="data.edu" :loading="loading.edu" :error="errors.edu" @pie-click="onPieClick" @retry="refresh" />
      <CategoryTreemap :data="data.category" :loading="loading.category" :error="errors.category" @category-click="onCategoryClick" @retry="refresh" />
      <SalaryFactor :data="data.factor" :loading="loading.factor" :error="errors.factor" @retry="refresh" />
      <div class="span-2">
        <TrendLine :data="data.trend" :loading="loading.trend" :error="errors.trend" @retry="refresh" />
      </div>
      <div class="panel notes">
        <h3 class="panel-title">口径说明</h3>
        <ul>
          <li>职位总量：状态正常且满足筛选的去重职位数</li>
          <li>薪资中位数：月薪区间中位数的中位数，剔除面议</li>
          <li>技能热度：命中职位数 ÷ 筛选后职位总数</li>
          <li>薪资筛选为区间重叠：15-25K 会命中 20-30K</li>
          <li>缺失日期补 0，不用 0 代替无薪资</li>
        </ul>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.hero h1 {
  font-size: 22px;
  margin: 0 0 4px;
}
.hero p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}
.hero-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.notes {
  font-size: 13px;
  color: var(--color-text-secondary);
}
.notes ul {
  margin: 4px 0 0;
  padding-left: 18px;
  line-height: 1.9;
}
@media (max-width: 1200px) {
  .metrics {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
@media (max-width: 720px) {
  .metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
