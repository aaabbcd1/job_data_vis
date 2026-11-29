<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: '—' },
  hint: { type: String, default: '' },
  loading: { type: Boolean, default: false }
})
</script>

<template>
  <div class="metric-card">
    <div class="label">{{ label }}</div>
    <div class="value">
      <el-skeleton v-if="loading" :rows="1" animated />
      <template v-else>{{ value }}</template>
    </div>
    <div v-if="hint" class="hint">{{ hint }}</div>
  </div>
</template>

<style scoped>
.metric-card {
  background: #fff;
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
  padding: 14px 16px;
  min-height: 92px;
}
.label {
  font-size: 12px;
  color: var(--color-text-secondary);
}
.value {
  font-size: 26px;
  font-weight: 600;
  color: var(--color-primary);
  margin-top: 6px;
  line-height: 1.2;
}
.hint {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 4px;
}
</style>
