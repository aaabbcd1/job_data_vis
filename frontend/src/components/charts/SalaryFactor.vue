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

const empty = computed(() => !props.data?.points?.length)
const option = computed(() => {
  const points = props.data?.points || []
  return {
    color: [COLORS[0], COLORS[2]],
    grid: { left: 56, right: 56, top: 36, bottom: 32 },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
    xAxis: { type: 'category', data: points.map((item) => item.name), axisLabel: { fontSize: 11 } },
    yAxis: [
      { type: 'value', name: '中位数(元)', splitLine: { lineStyle: { color: '#eef2f7' } } },
      { type: 'value', name: '职位数', splitLine: { show: false } }
    ],
    series: [
      {
        name: '薪资中位数',
        type: 'bar',
        barMaxWidth: 36,
        itemStyle: { borderRadius: [6, 6, 0, 0] },
        data: points.map((item) => item.salaryMedian)
      },
      {
        name: '职位数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 6,
        data: points.map((item) => item.count)
      }
    ]
  }
})
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">经验与薪资关系</h3>
    <p class="panel-subtitle">按业务枚举顺序展示，而非按数值排序</p>
    <BaseChart :option="option" :loading="loading" :empty="empty" :error="error" height="300px" @retry="emit('retry')" />
  </div>
</template>
