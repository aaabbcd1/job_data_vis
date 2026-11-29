<script setup>
import { computed, ref } from 'vue'
import { useFilterStore } from '@/stores/filter'
import { useMetaStore } from '@/stores/meta'

const filterStore = useFilterStore()
const metaStore = useMetaStore()
const keywordInput = ref(filterStore.keyword)

const ranges = [
  { label: '近 7 天', value: 7 },
  { label: '近 30 天', value: 30 },
  { label: '近 90 天', value: 90 },
  { label: '近 180 天', value: 180 }
]

const hasFilter = computed(() => filterStore.activeCount > 0)

function applyKeyword() {
  filterStore.apply({ keyword: keywordInput.value.trim() })
}

function applySalary() {
  filterStore.apply({
    salaryMin: filterStore.salaryMin ?? null,
    salaryMax: filterStore.salaryMax ?? null
  })
}

function reset() {
  keywordInput.value = ''
  filterStore.reset()
}
</script>

<template>
  <div class="filter-bar">
    <div class="row">
      <el-select :model-value="filterStore.range" style="width: 120px" @change="filterStore.apply({ range: $event })">
        <el-option v-for="item in ranges" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>

      <el-select
        :model-value="filterStore.cities"
        multiple
        collapse-tags
        collapse-tags-tooltip
        placeholder="城市（最多 20 个）"
        style="width: 240px"
        @change="filterStore.apply({ cities: $event })"
      >
        <el-option v-for="city in metaStore.cities" :key="city.code" :label="city.name" :value="city.code" />
      </el-select>

      <el-select
        :model-value="filterStore.education"
        placeholder="学历"
        clearable
        style="width: 110px"
        @change="filterStore.apply({ education: $event || '' })"
      >
        <el-option v-for="item in metaStore.educations" :key="item" :label="item" :value="item" />
      </el-select>

      <el-select
        :model-value="filterStore.experience"
        placeholder="经验"
        clearable
        style="width: 130px"
        @change="filterStore.apply({ experience: $event || '' })"
      >
        <el-option v-for="item in metaStore.experiences" :key="item" :label="item" :value="item" />
      </el-select>

      <el-select
        :model-value="filterStore.jobCategory"
        placeholder="岗位类别"
        clearable
        style="width: 130px"
        @change="filterStore.apply({ jobCategory: $event || '' })"
      >
        <el-option v-for="item in metaStore.categories" :key="item" :label="item" :value="item" />
      </el-select>
    </div>

    <div class="row">
      <el-input-number
        :model-value="filterStore.salaryMin"
        :min="0"
        :step="1000"
        :controls="false"
        placeholder="最低月薪"
        style="width: 120px"
        @change="filterStore.salaryMin = $event; applySalary()"
      />
      <span class="dash">-</span>
      <el-input-number
        :model-value="filterStore.salaryMax"
        :min="0"
        :step="1000"
        :controls="false"
        placeholder="最高月薪"
        style="width: 120px"
        @change="filterStore.salaryMax = $event; applySalary()"
      />
      <el-input
        v-model="keywordInput"
        placeholder="职位/公司关键词"
        clearable
        style="width: 220px"
        @keyup.enter="applyKeyword"
        @clear="applyKeyword"
      />
      <el-button type="primary" plain @click="applyKeyword">搜索</el-button>
      <el-button v-if="hasFilter" link type="primary" @click="reset">重置（{{ filterStore.activeCount }}）</el-button>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  background: #fff;
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
}
.row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.dash {
  color: var(--color-text-secondary);
}
</style>
