<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createTask, getProgress, listConfigs, listTasks, stopTask } from '@/api/admin'

const configs = ref([])
const selectedConfig = ref(null)
const tasks = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const progressMap = ref({})
const POLL_INTERVAL = Number(import.meta.env.VITE_POLL_INTERVAL || 3000)
let timer = null

async function loadConfigs() {
  const data = await listConfigs({ page: 1, size: 100 })
  configs.value = data.list
}

async function loadTasks() {
  loading.value = true
  try {
    const data = await listTasks({ page: page.value, size: size.value })
    tasks.value = data.list
    total.value = data.total
    await refreshProgress()
  } finally {
    loading.value = false
  }
}

async function refreshProgress() {
  const running = tasks.value.filter((task) => ['RUNNING', 'PENDING'].includes(task.status))
  for (const task of running) {
    try {
      progressMap.value[task.id] = await getProgress(task.id)
    } catch {
      // 单个任务进度失败不影响列表
    }
  }
}

async function trigger() {
  if (!selectedConfig.value) {
    ElMessage.warning('请选择采集配置')
    return
  }
  try {
    const key = crypto.randomUUID ? crypto.randomUUID() : String(Date.now())
    const data = await createTask({ configId: selectedConfig.value }, key)
    ElMessage.success(`任务已提交：${data.taskNo}`)
    await loadTasks()
  } catch {
    // 统一错误提示
  }
}

async function stop(row) {
  try {
    const data = await stopTask(row.id)
    ElMessage.success(data.forced ? '已强制停止' : '任务已停止')
    await loadTasks()
  } catch {
    // 统一错误提示
  }
}

function statusType(status) {
  return { SUCCESS: 'success', RUNNING: 'primary', FAILED: 'danger', STOPPED: 'info', PENDING: 'warning' }[status] || 'info'
}

onMounted(async () => {
  await loadConfigs()
  await loadTasks()
  timer = setInterval(refreshProgress, POLL_INTERVAL)
})

onBeforeUnmount(() => clearInterval(timer))
</script>

<template>
  <div class="page">
    <div class="head">
      <h1>采集任务</h1>
      <div class="actions">
        <el-select v-model="selectedConfig" placeholder="选择采集配置" style="width: 260px">
          <el-option
            v-for="config in configs"
            :key="config.id"
            :label="`${config.source} / ${config.keyword} / ${config.cityCode || '全国'}`"
            :value="config.id"
          />
        </el-select>
        <el-button type="primary" @click="trigger">立即采集</el-button>
        <el-button @click="loadTasks">刷新</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="tasks" stripe>
      <el-table-column prop="taskNo" label="任务号" width="200" />
      <el-table-column prop="source" label="数据源" width="140" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="进度" width="180">
        <template #default="{ row }">
          <span v-if="progressMap[row.id]">
            {{ progressMap[row.id].pageDone }}/{{ progressMap[row.id].pageTotal }} 页，
            入库 {{ progressMap[row.id].savedCount }}，失败 {{ progressMap[row.id].failCount }}
          </span>
          <span v-else>{{ row.pageDone }}/{{ row.pageTotal }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="triggerBy" label="触发人" width="110" />
      <el-table-column prop="errorMsg" label="错误摘要" min-width="200" show-overflow-tooltip />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="['RUNNING', 'PENDING'].includes(row.status)"
            link
            type="danger"
            @click="stop(row)"
          >停止</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      layout="total, prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @change="loadTasks"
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
