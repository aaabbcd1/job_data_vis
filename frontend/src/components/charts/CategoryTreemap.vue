<script setup>
import { computed } from 'vue'
import BaseChart from './BaseChart.vue'
import { COLORS } from '@/utils/echarts'
import { formatPercent } from '@/utils/format'

const props = defineProps({
  data: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
const emit = defineEmits(['category-click', 'retry'])

const empty = computed(() => !props.data?.categories?.length)
const option = computed(() => ({
  color: COLORS,
  tooltip: {
    formatter: (params) => {
      const item = params.data
      return `${item.name}<br/>职位数：${item.value}<br/>占比：${formatPercent(item.ratio)}`
    }
  },
  series: [{
    type: 'treemap',
    roam: false,
    nodeClick: false,
    breadcrumb: { show: false },
    width: '96%',
    height: '92%',
    label: { show: true, formatter: (params) => `${params.name}\n${params.value}` },
    itemStyle: { borderColor: '#fff', borderWidth: 2, gapWidth: 2 },
    data: (props.data?.categories || []).map((item) => ({
      name: item.category,
      value: item.count,
      ratio: item.ratio
    }))
  }]
}))

function onClick(params) {
  if (params.name) emit('category-click', params.name)
}
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">岗位类别结构</h3>
    <p class="panel-subtitle">面积代表职位数；点击可筛选</p>
    <BaseChart
      :option="option"
      :loading="loading"
      :empty="empty"
      :error="error"
      height="300px"
      @chart-click="onClick"
      @retry="emit('retry')"
    />
  </div>
</template>
