<script setup>
defineProps({
  text: { type: String, default: '当前条件下暂无数据，试试放宽筛选' }
})
</script>

<template>
  <div class="empty">
    <div class="empty-icon">∅</div>
    <p>{{ text }}</p>
  </div>
</template>

<style scoped>
.empty {
  color: var(--color-text-secondary);
  font-size: 13px;
  text-align: center;
  padding: 24px 8px;
}
.empty-icon {
  font-size: 28px;
  color: #cbd5e1;
  margin-bottom: 6px;
}
</style>
