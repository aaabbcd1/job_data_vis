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
const emit = defineEmits(['pie-click', 'retry'])

function buildOption(list) {
  return {
    color: COLORS,
    tooltip: { formatter: (params) => `${params.name}<br/>${params.value} 条（${formatPercent(params.data.ratio)}）` },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['38%', '64%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: { show: false },
      data: (list || []).map((item) => ({ name: item.name, value: item.count, ratio: item.ratio }))
    }]
  }
}

const eduEmpty = computed(() => !props.data?.education?.length)
const expEmpty = computed(() => !props.data?.experience?.length)
const eduOption = computed(() => buildOption(props.data?.education))
const expOption = computed(() => buildOption(props.data?.experience))

function onClick(dimension, params) {
  emit('pie-click', { dimension, name: params.name })
}
</script>

<template>
  <div class="panel">
    <h3 class="panel-title">学历与经验分布</h3>
    <p class="panel-subtitle">点击扇区可按该维度筛选</p>
    <div class="pies">
      <div>
        <div class="pie-label">学历</div>
        <BaseChart
          :option="eduOption"
          :loading="loading"
          :empty="eduEmpty"
          :error="error"
          height="250px"
          @chart-click="(params) => onClick('education', params)"
          @retry="emit('retry')"
        />
      </div>
      <div>
        <div class="pie-label">经验</div>
        <BaseChart
          :option="expOption"
          :loading="loading"
          :empty="expEmpty"
          :error="error"
          height="250px"
          @chart-click="(params) => onClick('experience', params)"
          @retry="emit('retry')"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.pies {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.pie-label {
  text-align: center;
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>
