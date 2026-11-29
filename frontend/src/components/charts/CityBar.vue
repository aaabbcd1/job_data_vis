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
const emit = defineEmits(['city-click', 'retry'])

const empty = computed(() => !props.data || !props.data.cities?.length)
const option = computed(() => {
  const cities = [...(props.data?.cities || [])].reverse()
  return {
    color: [COLORS[0]],
    grid: { left: 64, right: 32, top: 20, bottom: 24 },
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const item = params[0]
        const city = cities[item.dataIndex] || {}
        return `${city.cityName}<br/>职位数：${item.value}<br/>占比：${formatPercent(city.ratio)}`
      }
    },
    xAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2f7' } } },
    yAxis: { type: 'category', data: cities.map((item) => item.cityName), axisLine: { lineStyle: { color: '#cbd5e1' } } },
    series: [{
      type: 'bar',
      data: cities.map((item) => item.count),
      barMaxWidth: 16,
      itemStyle: { borderRadius: [0, 6, 6, 0] }
    }]
  }
})

function onClick(params) {
  const city = props.data?.cities?.find((item) => item.cityName === params.name)
  if (city) emit('city-click', city.cityCode)
}
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">城市职位对比</h3>
    <p class="panel-subtitle">点击城市柱可联动筛选</p>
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
