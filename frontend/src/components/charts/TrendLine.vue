<script setup>
import { computed } from 'vue'
import BaseChart from './BaseChart.vue'
import { COLORS } from '@/utils/echarts'

const props = defineProps({
  data: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
const emit = defineEmits(['retry'])

const empty = computed(() => !props.data?.dates?.length)
const option = computed(() => ({
  color: [COLORS[5], COLORS[2]],
  grid: { left: 48, right: 56, top: 36, bottom: 32 },
  tooltip: { trigger: 'axis' },
  legend: { top: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
  xAxis: {
    type: 'category',
    data: props.data?.dates || [],
    axisLabel: { formatter: (value) => value.slice(5), fontSize: 11 }
  },
  yAxis: [
    { type: 'value', name: '职位数', splitLine: { lineStyle: { color: '#eef2f7' } } },
    { type: 'value', name: '中位数(元)', splitLine: { show: false } }
  ],
  series: [
    { name: '日新增', type: 'bar', data: props.data?.jobCount || [], barMaxWidth: 14 },
    {
      name: '薪资中位数',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      connectNulls: false,
      symbolSize: 6,
      data: props.data?.salaryMedian || []
    }
  ]
}))
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">日新增与薪资趋势</h3>
    <p class="panel-subtitle">缺失日期补 0；无有效薪资的日期保持断点</p>
    <BaseChart :option="option" :loading="loading" :empty="empty" :error="error" height="300px" @retry="emit('retry')" />
  </div>
</template>
