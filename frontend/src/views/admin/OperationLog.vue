<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listLogs } from '@/api/admin'
import { formatDateTime } from '@/utils/format'

const query = reactive({ operator: '', action: '', page: 1, size: 20 })
const rows = ref([])
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await listLogs({ ...query })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="head">
      <h1>操作日志</h1>
      <div class="actions">
        <el-input v-model="query.operator" placeholder="操作人" clearable style="width: 160px" @keyup.enter="search" />
        <el-input v-model="query.action" placeholder="动作，如 LOGIN" clearable style="width: 180px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>
    <el-table v-loading="loading" :data="rows" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="operator" label="操作人" width="120" />
      <el-table-column prop="action" label="动作" width="180" />
      <el-table-column prop="target" label="对象" min-width="160" show-overflow-tooltip />
      <el-table-column prop="result" label="结果" width="100" />
      <el-table-column prop="errorMsg" label="错误" min-width="160" show-overflow-tooltip />
      <el-table-column prop="costMs" label="耗时(ms)" width="100" />
      <el-table-column label="时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @change="load"
    />
  </div>
</template>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
h1 {
  font-size: 20px;
  margin: 0;
}
.actions {
  display: flex;
  gap: 8px;
}
</style>
