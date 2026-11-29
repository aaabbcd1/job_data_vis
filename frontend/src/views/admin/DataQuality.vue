<script setup>
import { onMounted, ref } from 'vue'
import { getQuality } from '@/api/admin'
import { formatDateTime, formatNumber, formatPercent } from '@/utils/format'

const data = ref(null)

onMounted(async () => {
  try {
    data.value = await getQuality()
  } catch {
    // 统一错误提示
  }
})
</script>

<template>
  <div class="page">
    <h1 class="title">数据质量</h1>
    <div v-if="data" class="grid">
      <div class="panel metric">
        <span>职位总量</span>
        <strong>{{ formatNumber(data.total) }}</strong>
      </div>
      <div class="panel metric">
        <span>今日新增</span>
        <strong>{{ formatNumber(data.todayNew) }}</strong>
        <small>昨日 {{ formatNumber(data.yesterdayNew) }}，环比 {{ formatPercent(data.dayOverDay) }}</small>
      </div>
      <div class="panel metric">
        <span>重复率</span>
        <strong>{{ formatPercent(data.duplicateRate, 2) }}</strong>
        <small>指纹重复组数 ÷ 总量</small>
      </div>
      <div class="panel metric">
        <span>清洗失败率</span>
        <strong>{{ formatPercent(data.cleanFailRate, 2) }}</strong>
        <small>近 7 天 job_raw 解析失败</small>
      </div>
      <div class="panel metric">
        <span>字段完整率</span>
        <strong>{{ formatPercent(data.fieldCompleteRate, 2) }}</strong>
        <small>标题/公司/城市/薪资完整</small>
      </div>
      <div class="panel metric">
        <span>最近入库</span>
        <strong class="small-value">{{ formatDateTime(data.latestCrawlTime) }}</strong>
      </div>
    </div>
    <p class="tip">
      指标口径：重复率反映同一职位在不同源站被重复收录的比例；清洗失败率来自原始层解析状态；
      字段完整率用于衡量清洗管道质量，低于 90% 需排查解析器。
    </p>
  </div>
</template>

<style scoped>
.title {
  font-size: 20px;
  margin: 0 0 16px;
}
.metric {
  min-height: 120px;
  gap: 6px;
}
.metric span {
  font-size: 13px;
  color: var(--color-text-secondary);
}
.metric strong {
  font-size: 26px;
  color: var(--color-primary);
}
.metric .small-value {
  font-size: 16px;
  color: var(--color-text);
}
.metric small {
  font-size: 12px;
  color: var(--color-text-secondary);
}
.tip {
  margin-top: 16px;
  font-size: 12px;
  color: var(--color-text-secondary);
  line-height: 1.8;
}
</style>
