<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteJob, exportJobs } from '@/api/admin'
import { searchJobs } from '@/api/job'

const query = reactive({ page: 1, size: 20, keyword: '', cityCode: '', sort: 'newest' })
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const selected = ref([])

async function load() {
  loading.value = true
  try {
    const data = await searchJobs({ ...query })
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

async function removeRow(row) {
  try {
    await ElMessageBox.confirm(`确认下线职位「${row.title}」？`, '软删除确认', { type: 'warning' })
    await deleteJob(row.id)
    ElMessage.success('已下线')
    await load()
  } catch {
    // 取消或接口错误
  }
}

async function exportExcel() {
  try {
    const response = await exportJobs({ ...query })
    const blob = new Blob([response.data])
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `jobs_${Date.now()}.xlsx`
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    // 统一错误提示
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="head">
      <h1>职位管理</h1>
      <div class="actions">
        <el-input v-model="query.keyword" placeholder="职位/公司" clearable style="width: 200px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="exportExcel">导出 Excel</el-button>
      </div>
    </div>
    <el-table v-loading="loading" :data="rows" stripe @selection-change="selected = $event">
      <el-table-column type="selection" width="46" />
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="title" label="职位" min-width="180" />
      <el-table-column prop="companyName" label="公司" min-width="160" />
      <el-table-column prop="cityName" label="城市" width="90" />
      <el-table-column prop="salaryText" label="薪资" width="130" />
      <el-table-column prop="jobCategory" label="类别" width="90" />
      <el-table-column label="操作" width="90">
        <template #default="{ row }">
          <el-button link type="danger" @click="removeRow(row)">下线</el-button>
        </template>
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
