<script setup>
import { onMounted, ref } from 'vue'
import { getQuality } from '@/api/admin'
import { formatPercent } from '@/utils/format'

const quality = ref(null)

const entries = [
  { path: '/admin/tasks', title: '采集任务', desc: '触发、停止、查看进度与失败原因' },
  { path: '/admin/configs', title: '数据源配置', desc: '关键词、城市、页数与 cron 表达式' },
  { path: '/admin/jobs', title: '职位管理', desc: '检索、软删除与导出' },
  { path: '/admin/quality', title: '数据质量', desc: '新增、重复率、清洗失败率与完整率' },
  { path: '/admin/logs', title: '操作日志', desc: '登录、采集与删除等审计记录' }
]

onMounted(async () => {
  try {
    quality.value = await getQuality()
  } catch {
    // 统一错误提示
  }
})
</script>

<template>
  <div class="page">
    <h1 class="title">后台管理</h1>
    <el-alert
      v-if="quality"
      type="info"
      :closable="false"
      show-icon
      :title="`职位总量 ${quality.total}，今日新增 ${quality.todayNew}，字段完整率 ${formatPercent(quality.fieldCompleteRate)}`"
      style="margin-bottom: 16px"
    />
    <div class="cards">
      <router-link v-for="entry in entries" :key="entry.path" :to="entry.path" class="card">
        <h3>{{ entry.title }}</h3>
        <p>{{ entry.desc }}</p>
      </router-link>
    </div>
  </div>
</template>

<style scoped>
.title {
  font-size: 22px;
  margin: 0 0 16px;
}
.cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}
.card {
  display: block;
  background: #fff;
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
  padding: 20px;
  color: var(--color-text);
  transition: transform 0.15s ease;
}
.card:hover {
  transform: translateY(-2px);
}
.card h3 {
  margin: 0 0 6px;
  color: var(--color-primary);
}
.card p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.6;
}
</style>
