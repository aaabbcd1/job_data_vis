<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import echarts from '@/utils/echarts'
import EmptyState from '@/components/layout/EmptyState.vue'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '320px' },
  loading: { type: Boolean, default: false },
  empty: { type: Boolean, default: false },
  error: { type: String, default: '' }
})
const emit = defineEmits(['chart-click', 'retry'])

const el = ref(null)
let chart = null
let observer = null

function render() {
  if (chart) chart.setOption(props.option, true)
}

onMounted(() => {
  chart = echarts.init(el.value, null, { renderer: 'canvas' })
  render()
  chart.on('click', (params) => emit('chart-click', params))
  observer = new ResizeObserver(() => chart && chart.resize())
  observer.observe(el.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  observer = null
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div class="chart-wrap">
    <div ref="el" class="chart" :style="{ height }" />
    <div v-if="error" class="overlay">
      <el-button link type="primary" @click="emit('retry')">加载失败，点击重试</el-button>
    </div>
    <div v-else-if="empty" class="overlay">
      <EmptyState />
    </div>
    <div v-if="loading && !error" class="overlay loading">加载中…</div>
  </div>
</template>

<style scoped>
.chart-wrap {
  position: relative;
  width: 100%;
}
.chart {
  width: 100%;
}
.overlay {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.86);
  font-size: 13px;
  color: var(--color-text-secondary);
}
.loading {
  background: rgba(255, 255, 255, 0.55);
}
</style>
