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
const emit = defineEmits(['retry'])

const empty = computed(() => !props.data || props.data.validTotal === 0)
const option = computed(() => {
  const buckets = props.data?.buckets || []
  return {
    color: [COLORS[0]],
    grid: { left: 48, right: 16, top: 24, bottom: 32 },
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const item = params[0]
        const bucket = buckets[item.dataIndex] || {}
        return `${bucket.label}<br/>职位数：${item.value}<br/>占比：${formatPercent(bucket.ratio)}`
      }
    },
    xAxis: { type: 'category', data: buckets.map((item) => item.label), axisLine: { lineStyle: { color: '#cbd5e1' } } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2f7' } } },
    series: [{
      type: 'bar',
      data: buckets.map((item) => item.count),
      barMaxWidth: 40,
      itemStyle: { borderRadius: [6, 6, 0, 0] }
    }]
  }
})
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">薪资分布</h3>
    <p class="panel-subtitle">剔除面议与异常值；面议单独统计</p>
    <BaseChart :option="option" :loading="loading" :empty="empty" :error="error" height="300px" @retry="emit('retry')" />
    <p v-if="data" class="footnote">
      有效薪资 {{ data.validTotal.toLocaleString() }} 条，面议 {{ data.unknownCount.toLocaleString() }} 条（{{ formatPercent(data.unknownRatio) }}）
    </p>
  </div>
</template>

<style scoped>
.footnote {
  margin: 0 0 6px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
