<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listConfigs, updateConfig } from '@/api/admin'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const dialogVisible = ref(false)
const form = reactive({ id: null, keyword: '', cityCode: '', maxPage: 5, cronExpr: '0 2 * * *', enabled: true })

async function load() {
  const data = await listConfigs({ page: page.value, size: size.value })
  rows.value = data.list
  total.value = data.total
}

function edit(row) {
  Object.assign(form, {
    id: row.id,
    keyword: row.keyword,
    cityCode: row.cityCode,
    maxPage: row.maxPage,
    cronExpr: row.cronExpr,
    enabled: row.enabled === 1
  })
  dialogVisible.value = true
}

async function save() {
  try {
    await updateConfig(form.id, {
      keyword: form.keyword,
      cityCode: form.cityCode,
      maxPage: form.maxPage,
      cronExpr: form.cronExpr,
      enabled: form.enabled
    })
    ElMessage.success('配置已保存')
    dialogVisible.value = false
    await load()
  } catch {
    // 统一错误提示
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <h1 class="title">数据源配置</h1>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="cron 为 5 段表达式（分 时 日 月 周），默认每日 02:00 增量采集；变更由采集进程下一轮调度生效"
      style="margin-bottom: 16px"
    />
    <el-table :data="rows" stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="source" label="数据源" width="160" />
      <el-table-column prop="keyword" label="关键词" width="150" />
      <el-table-column prop="cityCode" label="城市代码" width="120" />
      <el-table-column prop="maxPage" label="最大页数" width="100" />
      <el-table-column prop="cronExpr" label="cron" width="160" />
      <el-table-column label="启用" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'" size="small">
            {{ row.enabled === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="90">
        <template #default="{ row }">
          <el-button link type="primary" @click="edit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      layout="total, prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @change="load"
    />

    <el-dialog v-model="dialogVisible" title="编辑采集配置" width="460px">
      <el-form label-width="90px">
        <el-form-item label="关键词"><el-input v-model="form.keyword" /></el-form-item>
        <el-form-item label="城市代码"><el-input v-model="form.cityCode" /></el-form-item>
        <el-form-item label="最大页数"><el-input-number v-model="form.maxPage" :min="1" :max="50" /></el-form-item>
        <el-form-item label="cron"><el-input v-model="form.cronExpr" placeholder="0 2 * * *" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.title {
  font-size: 20px;
  margin: 0 0 16px;
}
</style>
