<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { getJob, searchJobs, addFavorite } from '@/api/job'
import { useMetaStore } from '@/stores/meta'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const metaStore = useMetaStore()
const userStore = useUserStore()

const query = reactive({
  page: 1,
  size: 20,
  keyword: '',
  cityCode: '',
  education: '',
  experience: '',
  category: '',
  salaryMin: null,
  salaryMax: null,
  sort: 'newest'
})
const loading = ref(false)
const total = ref(0)
const rows = ref([])
const detail = ref(null)
const drawerVisible = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await searchJobs({ ...query })
    rows.value = data.list
    total.value = data.total
  } catch {
    // 统一错误提示
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  Object.assign(query, {
    page: 1, keyword: '', cityCode: '', education: '', experience: '',
    category: '', salaryMin: null, salaryMax: null, sort: 'newest'
  })
  load()
}

async function openDetail(row) {
  try {
    detail.value = await getJob(row.id)
    drawerVisible.value = true
  } catch {
    // 统一错误提示
  }
}

async function favorite() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/jobs' } })
    return
  }
  if (!detail.value) return
  try {
    await addFavorite(detail.value.id)
    ElMessage.success('已加入收藏')
  } catch {
    // 统一错误提示
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="职位或公司关键词"
        clearable
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-select v-model="query.cityCode" placeholder="城市" clearable filterable style="width: 130px" @change="search">
        <el-option v-for="city in metaStore.cities" :key="city.code" :label="city.name" :value="city.code" />
      </el-select>
      <el-select v-model="query.education" placeholder="学历" clearable style="width: 110px" @change="search">
        <el-option v-for="item in metaStore.educations" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.experience" placeholder="经验" clearable style="width: 130px" @change="search">
        <el-option v-for="item in metaStore.experiences" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="query.category" placeholder="类别" clearable style="width: 120px" @change="search">
        <el-option v-for="item in metaStore.categories" :key="item" :label="item" :value="item" />
      </el-select>
      <el-input-number v-model="query.salaryMin" :min="0" :step="1000" :controls="false" placeholder="最低月薪" style="width: 110px" @change="search" />
      <el-input-number v-model="query.salaryMax" :min="0" :step="1000" :controls="false" placeholder="最高月薪" style="width: 110px" @change="search" />
      <el-select v-model="query.sort" style="width: 130px" @change="search">
        <el-option label="最新入库" value="newest" />
        <el-option label="薪资从高到低" value="salaryDesc" />
        <el-option label="薪资从低到高" value="salaryAsc" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button link @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" stripe style="width: 100%" @row-click="openDetail">
      <el-table-column prop="title" label="职位" min-width="180" />
      <el-table-column prop="companyName" label="公司" min-width="160" />
      <el-table-column prop="cityName" label="城市" width="90" />
      <el-table-column prop="salaryText" label="薪资" width="130" />
      <el-table-column prop="education" label="学历" width="90" />
      <el-table-column prop="experience" label="经验" width="110" />
      <el-table-column prop="jobCategory" label="类别" width="90" />
      <el-table-column label="技能" min-width="180">
        <template #default="{ row }">
          <el-tag v-for="skill in row.skills.slice(0, 3)" :key="skill" size="small" style="margin-right: 4px">{{ skill }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="入库时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.firstCrawlTime) }}</template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @change="load"
    />

    <el-drawer v-model="drawerVisible" title="职位详情" size="480px">
      <template v-if="detail">
        <h2 class="job-title">{{ detail.title }}</h2>
        <p class="job-company">{{ detail.companyName }} · {{ detail.cityName }}{{ detail.district || '' }}</p>
        <p class="job-salary">{{ detail.salaryText }}</p>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="学历">{{ detail.education || '—' }}</el-descriptions-item>
          <el-descriptions-item label="经验">{{ detail.experience || '—' }}</el-descriptions-item>
          <el-descriptions-item label="类别">{{ detail.jobCategory || '—' }}</el-descriptions-item>
          <el-descriptions-item label="规模">{{ detail.companySize || '—' }}</el-descriptions-item>
          <el-descriptions-item label="行业">{{ detail.industry || '—' }}</el-descriptions-item>
          <el-descriptions-item label="发布日期">{{ detail.publishDate || '—' }}</el-descriptions-item>
        </el-descriptions>
        <p class="desc">{{ detail.description }}</p>
        <div class="tags">
          <el-tag v-for="skill in detail.skills" :key="skill" size="small">{{ skill }}</el-tag>
        </div>
        <el-button type="primary" plain style="margin-top: 16px" @click="favorite">收藏该职位</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
  background: #fff;
  padding: 12px 16px;
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
}
.job-title {
  margin: 0 0 4px;
  font-size: 20px;
}
.job-company {
  color: var(--color-text-secondary);
  font-size: 13px;
  margin: 0 0 8px;
}
.job-salary {
  color: #b45309;
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 12px;
}
.desc {
  font-size: 13px;
  line-height: 1.8;
  color: #334155;
  margin: 16px 0 8px;
  white-space: pre-wrap;
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
</style>
