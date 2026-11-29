<script setup>
import { computed } from 'vue'
import BaseChart from './BaseChart.vue'
import { formatPercent } from '@/utils/format'

const props = defineProps({
  data: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
const emit = defineEmits(['skill-click', 'retry'])

const empty = computed(() => !props.data || !props.data.skills?.length)
const option = computed(() => {
  const skills = props.data?.skills || []
  const maxRatio = Math.max(...skills.map((item) => item.ratio), 0.0001)
  const words = skills.map((item) => ({
    name: item.name,
    value: item.count,
    skillId: item.skillId,
    ratio: item.ratio,
    textStyle: {
      fontSize: 14 + Math.sqrt(item.ratio / maxRatio) * 34
    }
  }))
  return {
    tooltip: {
      formatter: (params) => `${params.name}<br/>职位数：${params.value}<br/>热度：${formatPercent(params.data.ratio)}`
    },
    series: [{
      type: 'wordCloud',
      shape: 'circle',
      width: '96%',
      height: '92%',
      sizeRange: [14, 48],
      rotationRange: [0, 0],
      gridSize: 10,
      drawOutOfBound: false,
      textStyle: { color: () => ['#2E5C9A', '#3E8E7E', '#C58B3A', '#8A5A9E', '#B5544C'][Math.floor(Math.random() * 5)] },
      data: words
    }]
  }
})

function onClick(params) {
  if (params.data?.skillId != null) emit('skill-click', params.data.skillId)
}
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">技能热度</h3>
    <p class="panel-subtitle">字号按职位覆盖率映射；点击可筛选</p>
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
